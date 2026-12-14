package de.druckwerk.filament.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditLocation
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import de.druckwerk.filament.R
import de.druckwerk.filament.data.DryingIntervals
import de.druckwerk.filament.data.ScanMode
import de.druckwerk.filament.data.ScanVibration
import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.data.dryingStatusLabel
import de.druckwerk.filament.data.formatDryingDuration
import de.druckwerk.filament.data.formatIsoDate
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    spool: Spool?,
    loading: Boolean,
    openWeightOnStart: Boolean = false,
    spools: List<Spool> = emptyList(),
    detailSwipe: Boolean = true,
    groupSameSpools: Boolean = true,
    readOnly: Boolean = false,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onEdit: () -> Unit,
    onSaveWeight: (
        measured: String,
        location: String,
        shelf: String,
        compartment: String,
        spoolWeight: String,
    ) -> Unit,
    onSaveLocation: (location: String, shelf: String, compartment: String) -> Unit = { _, _, _ -> },
    onSaveNote: (String) -> Unit = {},
    onSavePrinter: (printer: String, slot: String) -> Unit = { _, _ -> },
    onSaveTemperatures: (Map<String, String>) -> Unit = {},
    onSaveSpeeds: (Map<String, String>) -> Unit = {},
    onSaveArticle: (Map<String, String>) -> Unit = {},
    onSaveDrying: (date: String) -> Unit = {},
    onSaveLocked: (Boolean) -> Unit = {},
    inWatchlist: Boolean = false,
    onToggleWatchlist: () -> Unit = {},
    showWatchlist: Boolean = true,
    dryingIntervals: DryingIntervals = DryingIntervals(),
    today: LocalDate = LocalDate.now(),
    showDrying: Boolean = true,
    scanMode: ScanMode = ScanMode.BOTH,
    scanVibration: ScanVibration = ScanVibration.MEDIUM,
    onCopy: (String) -> Unit = {},
    onNavigate: (String) -> Unit = {},
    onDelete: () -> Unit,
    onCreateMissing: () -> Unit,
) {
    var showWeightDialog by remember(openWeightOnStart, readOnly) {
        mutableStateOf(openWeightOnStart && !readOnly)
    }
    // Über „Gewicht erfassen“ in der Gewichte-Karte nur das Gewicht ändern;
    // aus Scan/NFC heraus öffnet sich die Schnelländerung.
    var weightQuickChange by remember(openWeightOnStart) {
        mutableStateOf(openWeightOnStart)
    }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showCopyDialog by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showPrinterDialog by remember { mutableStateOf(false) }
    var showSameDialog by remember { mutableStateOf(false) }
    var showNfcDialog by remember { mutableStateOf(false) }
    var showDryingDialog by remember { mutableStateOf(false) }
    var showTemperatureDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showArticleDialog by remember { mutableStateOf(false) }
    val knownLocations = remember(spools) { knownValues(spools) { it.location } }
    val knownShelves = remember(spools) { knownValues(spools) { it.shelf } }
    val knownCompartments = remember(spools) { knownValues(spools) { it.compartment } }
    val knownPrinters = remember(spools) { knownValues(spools) { it.printer } }
    val identicalSpools = remember(spool, spools) {
        spool?.let { sameSpools(it, spools) }.orEmpty()
    }
    val paging = remember(spools, spool?.id, detailSwipe, groupSameSpools) {
        if (!detailSwipe) {
            SpoolPaging(previous = null, next = null, position = 0, total = 0)
        } else {
            val id = spool?.id.orEmpty()
            pagingFor(materialGroupSpools(spools, id, groupSameSpools), id)
        }
    }

    val context = LocalContext.current
    val nfcReady = remember(context) { nfcSupported(context) }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
                title = { Text(spool?.id ?: "Spule") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Zurück")
                    }
                },
                actions = {
                    if (spool != null && !readOnly) {
                        if (scanMode.usesNfc && nfcReady) {
                            IconButton(onClick = { showNfcDialog = true }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_nfc),
                                    contentDescription = "NFC-Tag beschreiben",
                                )
                            }
                        }
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Default.Edit, contentDescription = "Bearbeiten")
                        }
                        IconButton(onClick = { showCopyDialog = true }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Spule kopieren")
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Löschen")
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (spool == null) {
            if (loading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                MissingState(
                    onRefresh = onRefresh,
                    onCreate = onCreateMissing,
                    canCreate = !readOnly,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                )
            }
        } else {
            DetailContent(
                spool = spool,
                readOnly = readOnly,
                paging = paging,
                swipeEnabled = detailSwipe,
                sameSpools = identicalSpools,
                onShowSame = { showSameDialog = true },
                onNavigate = onNavigate,
                onWeightClick = {
                    weightQuickChange = false
                    showWeightDialog = true
                },
                onLocationClick = { showLocationDialog = true },
                onNoteClick = { showNoteDialog = true },
                onPrinterClick = { showPrinterDialog = true },
                onTemperatureClick = { showTemperatureDialog = true },
                onSpeedClick = { showSpeedDialog = true },
                onArticleClick = { showArticleDialog = true },
                onDryingClick = { showDryingDialog = true },
                onLockedChange = onSaveLocked,
                inWatchlist = inWatchlist,
                onToggleWatchlist = onToggleWatchlist,
                showWatchlist = showWatchlist,
                dryingIntervals = dryingIntervals,
                today = today,
                showDrying = showDrying,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )
        }
    }

    if (spool != null && showWeightDialog) {
        WeightDialog(
            spool = spool,
            knownLocations = knownLocations,
            knownShelves = knownShelves,
            knownCompartments = knownCompartments,
            onDismiss = { showWeightDialog = false },
            onSave = { measured, location, shelf, compartment, spoolWeight ->
                onSaveWeight(measured, location, shelf, compartment, spoolWeight)
                showWeightDialog = false
            },
            onDelete = {
                showWeightDialog = false
                onDelete()
            },
            inWatchlist = inWatchlist,
            locked = spool.locked,
            onToggleWatchlist = onToggleWatchlist,
            onToggleLocked = if (readOnly) null else onSaveLocked,
            showWatchlist = showWatchlist,
            quickChange = weightQuickChange,
        )
    }

    if (spool != null && showDeleteDialog) {
        Dialog(
            onDismissRequest = { showDeleteDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Spule löschen?",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "${spool.id} (${spool.displayName}) wird aus der Tabelle entfernt.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Du kannst das Löschen kurz über „Rückgängig“ zurücknehmen.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { showDeleteDialog = false },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Abbrechen")
                        }
                        Button(
                            onClick = {
                                showDeleteDialog = false
                                onDelete()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            ),
                        ) {
                            Text("Löschen")
                        }
                    }
                }
            }
        }
    }

    if (spool != null && showCopyDialog) {
        CopySpoolDialog(
            spools = spools,
            onDismiss = { showCopyDialog = false },
            onCopy = { id ->
                showCopyDialog = false
                onCopy(id)
            },
        )
    }

    if (spool != null && showLocationDialog) {
        LocationDialog(
            location = spool.location,
            shelf = spool.shelf,
            compartment = spool.compartment,
            knownLocations = knownLocations,
            knownShelves = knownShelves,
            knownCompartments = knownCompartments,
            onDismiss = { showLocationDialog = false },
            onSave = { location, shelf, compartment ->
                showLocationDialog = false
                onSaveLocation(location, shelf, compartment)
            },
        )
    }

    if (spool != null && showNoteDialog) {
        NoteDialog(
            note = spool.note,
            onDismiss = { showNoteDialog = false },
            onSave = { note ->
                showNoteDialog = false
                onSaveNote(note)
            },
        )
    }

    if (spool != null && showPrinterDialog) {
        PrinterDialog(
            printer = spool.printer,
            slot = spool.printerSlot,
            knownPrinters = knownPrinters,
            onDismiss = { showPrinterDialog = false },
            onSave = { printer, slot ->
                showPrinterDialog = false
                onSavePrinter(printer, slot)
            },
        )
    }

    if (spool != null && showTemperatureDialog) {
        TemperatureEditDialog(
            spool = spool,
            onDismiss = { showTemperatureDialog = false },
            onSave = { fields ->
                showTemperatureDialog = false
                onSaveTemperatures(fields)
            },
        )
    }

    if (spool != null && showSpeedDialog) {
        SpeedEditDialog(
            spool = spool,
            onDismiss = { showSpeedDialog = false },
            onSave = { fields ->
                showSpeedDialog = false
                onSaveSpeeds(fields)
            },
        )
    }

    if (spool != null && showArticleDialog) {
        ArticleEditDialog(
            spool = spool,
            onDismiss = { showArticleDialog = false },
            onSave = { fields ->
                showArticleDialog = false
                onSaveArticle(fields)
            },
        )
    }

    if (spool != null && showSameDialog) {
        SameSpoolsDialog(
            spools = identicalSpools,
            onDismiss = { showSameDialog = false },
            onOpen = onNavigate,
            readOnly = readOnly,
        )
    }

    if (spool != null && showNfcDialog) {
        NfcWriteDialog(
            spoolId = spool.id,
            onDismiss = { showNfcDialog = false },
            vibration = scanVibration,
        )
    }

    if (spool != null && showDryingDialog) {
        Dialog(
            onDismissRequest = { showDryingDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            GlassDialogSurface {
                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        ImageVector.vectorResource(R.drawable.ic_tumble_dryer),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Trocknung eintragen?",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Für ${spool.id} wird das heutige Datum " +
                            "(${formatIsoDate(today.toString())}) als letzte Trocknung " +
                            "gespeichert.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { showDryingDialog = false },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Abbrechen")
                        }
                        Button(
                            onClick = {
                                showDryingDialog = false
                                onSaveDrying(today.toString())
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Eintragen")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun DetailContent(
    spool: Spool,
    readOnly: Boolean,
    paging: SpoolPaging,
    swipeEnabled: Boolean = true,
    sameSpools: List<Spool> = emptyList(),
    onShowSame: () -> Unit = {},
    onNavigate: (String) -> Unit,
    onWeightClick: () -> Unit,
    onLocationClick: () -> Unit,
    onNoteClick: () -> Unit,
    onPrinterClick: () -> Unit = {},
    onTemperatureClick: () -> Unit = {},
    onSpeedClick: () -> Unit = {},
    onArticleClick: () -> Unit = {},
    onDryingClick: () -> Unit = {},
    onLockedChange: (Boolean) -> Unit = {},
    inWatchlist: Boolean = false,
    onToggleWatchlist: () -> Unit = {},
    showWatchlist: Boolean = true,
    dryingIntervals: DryingIntervals = DryingIntervals(),
    today: LocalDate = LocalDate.now(),
    showDrying: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val actionColors = IconButtonDefaults.outlinedIconButtonColors(
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    val actionBorder = BorderStroke(
        width = 1.dp,
        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.28f),
    )
    var showColorView by remember { mutableStateOf(false) }
    var lockedNotice by remember { mutableStateOf(false) }
    val swipe = if (!swipeEnabled) {
        Modifier
    } else {
        Modifier.pointerInput(spool.id, paging.previous?.id, paging.next?.id) {
            var drag = 0f
            detectHorizontalDragGestures(
                onDragStart = { drag = 0f },
                onHorizontalDrag = { _, amount -> drag += amount },
                onDragEnd = {
                    val threshold = 72.dp.toPx()
                    when {
                        drag <= -threshold -> paging.next?.let { onNavigate(it.id) }
                        drag >= threshold -> paging.previous?.let { onNavigate(it.id) }
                    }
                    drag = 0f
                },
                onDragCancel = { drag = 0f },
            )
        }
    }
    LazyColumn(
        modifier = modifier.then(swipe),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClickLabel = null,
                        onLongClickLabel = if (readOnly) null else "Gewicht erfassen",
                        onClick = {},
                        onLongClick = if (readOnly) null else onWeightClick,
                    ),
                contentPadding = PaddingValues(0.dp),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.Top) {
                            SpoolColorTile(
                                hex = spool.colorHex,
                                size = 92.dp,
                                onClick = { showColorView = true },
                            )
                            Spacer(Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = spool.material.ifBlank { spool.displayName },
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    // Merkliste, Sperre und gleiche Spulen sitzen
                                    // auf derselben Höhe wie die Materialbezeichnung.
                                    CompositionLocalProvider(
                                        LocalMinimumInteractiveComponentSize provides Dp.Unspecified,
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (showWatchlist) {
                                                IconButton(
                                                    onClick = {
                                                        val adding = !inWatchlist
                                                        onToggleWatchlist()
                                                        if (adding && spool.locked) {
                                                            lockedNotice = true
                                                        }
                                                    },
                                                    modifier = Modifier.size(34.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = if (inWatchlist) {
                                                            Icons.Default.Bookmark
                                                        } else {
                                                            Icons.Default.BookmarkBorder
                                                        },
                                                        contentDescription = if (inWatchlist) {
                                                            "Von der Merkliste entfernen"
                                                        } else {
                                                            "Zur Merkliste hinzufügen"
                                                        },
                                                        tint = if (inWatchlist) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme
                                                                .onSurfaceVariant
                                                        },
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                }
                                            }
                                            if (readOnly) {
                                                if (spool.locked) {
                                                    Icon(
                                                        Icons.Default.Lock,
                                                        contentDescription = "Gesperrt",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            } else {
                                                IconButton(
                                                    onClick = {
                                                        onLockedChange(!spool.locked)
                                                    },
                                                    modifier = Modifier.size(34.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = if (spool.locked) {
                                                            Icons.Default.Lock
                                                        } else {
                                                            Icons.Default.LockOpen
                                                        },
                                                        contentDescription = if (spool.locked) {
                                                            "Sperre aufheben"
                                                        } else {
                                                            "Spule sperren"
                                                        },
                                                        tint = if (spool.locked) {
                                                            MaterialTheme.colorScheme.error
                                                        } else {
                                                            MaterialTheme.colorScheme
                                                                .onSurfaceVariant
                                                        },
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                }
                                            }
                                            if (sameSpools.isNotEmpty()) {
                                                IconButton(
                                                    onClick = onShowSame,
                                                    modifier = Modifier.size(34.dp),
                                                ) {
                                                    Icon(
                                                        Icons.Default.Layers,
                                                        contentDescription = "Gleiche Spulen " +
                                                            "anzeigen (${sameSpools.size})",
                                                        tint = MaterialTheme.colorScheme
                                                            .onSurfaceVariant,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (spool.color.isNotBlank()) {
                                    Text(
                                        text = spool.color,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(end = 104.dp),
                                    )
                                }
                                if (spool.manufacturer.isNotBlank()) {
                                    Text(
                                        text = spool.manufacturer,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(end = 104.dp),
                                    )
                                }
                                Text(
                                    text = spool.id,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    modifier = Modifier.padding(end = 104.dp),
                                )
                            }
                        }
                        Text(
                            text = formatGrams(spool.remaining),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.BottomEnd),
                        )
                    }
                }
            }
        }

        if (paging.total > 1) {
            item {
                Text(
                    text = "${paging.position} von ${paging.total}",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        item {
            val hasFast = spool.nozzleFastMin != null || spool.nozzleFastMax != null
            DetailInfoCard(
                title = "Drucktemperaturen",
                readOnly = readOnly,
                action = {
                    if (!readOnly) {
                        OutlinedIconButton(
                            onClick = onTemperatureClick,
                            modifier = Modifier.size(34.dp),
                            colors = actionColors,
                            border = actionBorder,
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Drucktemperaturen bearbeiten",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                rows = listOf(
                    (if (hasFast) "Düse (HS)" else "Düse") to formatNozzleTemperature(
                        spool.nozzleMin,
                        spool.nozzleMax,
                        spool.nozzleFastMin,
                        spool.nozzleFastMax,
                    ),
                    "Bett" to formatTemperature(spool.bedMin, spool.bedMax),
                    "Erste Schicht" to (spool.firstLayerTemp?.let { "$it °C" } ?: "–"),
                ),
            )
        }

        item {
            val hasFastSpeed =
                spool.printSpeedFastMin != null || spool.printSpeedFastMax != null
            DetailInfoCard(
                title = "Druckgeschwindigkeiten",
                readOnly = readOnly,
                action = {
                    if (!readOnly) {
                        OutlinedIconButton(
                            onClick = onSpeedClick,
                            modifier = Modifier.size(34.dp),
                            colors = actionColors,
                            border = actionBorder,
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Druckgeschwindigkeiten bearbeiten",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                rows = listOf(
                    "Erste Schicht" to formatSpeed(spool.firstLayerSpeed),
                    (if (hasFastSpeed) "Normal (HS)" else "Normal") to formatPrintSpeed(
                        spool.printSpeedMin,
                        spool.printSpeedMax,
                        spool.printSpeedFastMin,
                        spool.printSpeedFastMax,
                    ),
                    "Ironing" to formatSpeed(spool.ironingSpeed),
                ),
            )
        }

        item {
            DetailInfoCard(
                title = "Gewichte",
                readOnly = readOnly,
                action = {
                    if (!readOnly) {
                        OutlinedIconButton(
                            onClick = onWeightClick,
                            modifier = Modifier.size(34.dp),
                            colors = actionColors,
                            border = actionBorder,
                        ) {
                            Icon(
                                Icons.Default.Scale,
                                contentDescription = "Gewicht erfassen",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                rows = listOf(
                    "Messwert" to formatGrams(spool.measuredWeight),
                    "Leere Spule" to if (spool.spoolWeight == 0) {
                        "Refill (ohne Spule)"
                    } else {
                        formatGrams(spool.spoolWeight)
                    },
                    "Rest" to formatRest(spool.remaining, spool.restMeters),
                ),
            )
        }

        item {
            DetailInfoCard(
                title = "Lagerort",
                readOnly = readOnly,
                action = {
                    if (!readOnly) {
                        OutlinedIconButton(
                            onClick = onLocationClick,
                            modifier = Modifier.size(34.dp),
                            colors = actionColors,
                            border = actionBorder,
                        ) {
                            Icon(
                                Icons.Default.EditLocation,
                                contentDescription = "Lagerort bearbeiten",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                rows = listOf(
                    "Ort" to spool.location.ifBlank { "–" },
                    "Regal" to spool.shelf.ifBlank { "–" },
                    "Fach" to spool.compartment.ifBlank { "–" },
                ),
            )
        }

        item {
            DetailInfoCard(
                title = "Drucker",
                readOnly = readOnly,
                action = {
                    if (!readOnly) {
                        OutlinedIconButton(
                            onClick = onPrinterClick,
                            modifier = Modifier.size(34.dp),
                            colors = actionColors,
                            border = actionBorder,
                        ) {
                            Icon(
                                Icons.Default.Print,
                                contentDescription = "Druckerzuordnung bearbeiten",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                rows = listOf(
                    "Drucker" to spool.printer.ifBlank { "–" },
                    "Slot / AMS" to spool.printerSlot.ifBlank { "–" },
                ),
            )
        }

        if (!readOnly ||
            spool.lastDried.isNotBlank() ||
            spool.dryTemp != null ||
            spool.dryDuration != null
        ) {
            item {
                InfoCard(
                    title = "Trocknung",
                    action = {
                        if (!readOnly) {
                            OutlinedIconButton(
                                onClick = onDryingClick,
                                modifier = Modifier.size(34.dp),
                                colors = actionColors,
                                border = actionBorder,
                            ) {
                                Icon(
                                    ImageVector.vectorResource(R.drawable.ic_tumble_dryer),
                                    contentDescription = "Heute getrocknet",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                ) {
                    InfoRow(
                        "Temperatur",
                        spool.dryTemp?.let { "$it °C" } ?: "–",
                    )
                    InfoRow(
                        "Dauer",
                        formatDryingDuration(spool.dryDuration),
                    )
                    InfoRow(
                        "Intervall",
                        "${dryingIntervals.daysFor(spool.material)} Tage",
                    )
                    InfoRow(
                        "Zuletzt getrocknet",
                        if (spool.lastDried.isBlank()) "Nicht erfasst" else {
                            formatIsoDate(spool.lastDried)
                        },
                    )
                    InfoRow(
                        "Status",
                        when {
                            !showDrying -> "Erinnerung aus"
                            spool.lastDried.isBlank() -> "Nicht erfasst"
                            else -> spool.dryingStatusLabel(today, dryingIntervals)
                        },
                    )
                }
            }
        }

        item {
            DetailInfoCard(
                title = "Artikel",
                readOnly = readOnly,
                action = {
                    if (!readOnly) {
                        OutlinedIconButton(
                            onClick = onArticleClick,
                            modifier = Modifier.size(34.dp),
                            colors = actionColors,
                            border = actionBorder,
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Artikel bearbeiten",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                rows = buildList {
                    add("Material" to spool.material.ifBlank { "–" })
                    add("Hersteller" to spool.manufacturer.ifBlank { "–" })
                    add("Artikelnummer" to spool.articleNumber.ifBlank { "–" })
                    add("Farbe" to spool.color.ifBlank { "–" })
                    add("Farbwert" to spool.colorHex.ifBlank { "–" })
                    // Füllgewicht nur zeigen, wenn es in der Tabelle steht.
                    spool.fillWeight?.let { add("Füllgewicht" to formatGrams(it)) }
                    add("Dichte" to formatDensity(spool.density))
                    add("Preis" to formatPrice(spool.price))
                    add("Bezugsquelle" to spool.source.ifBlank { "–" })
                },
            )
        }

        // In der Nur-Lese-Ansicht nur zeigen, wenn es etwas zu lesen gibt.
        if (!readOnly || spool.note.isNotBlank()) {
            item {
                InfoCard(
                    title = "Notizen",
                    action = {
                        if (!readOnly) {
                            OutlinedIconButton(
                                onClick = onNoteClick,
                                modifier = Modifier.size(34.dp),
                                colors = actionColors,
                                border = actionBorder,
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Notiz bearbeiten",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                ) {
                    if (spool.note.isBlank()) {
                        Text(
                            text = "Keine Notiz",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = spool.note,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }

        if (spool.createdAt.isNotBlank()) {
            item {
                Text(
                    text = "Angelegt am ${formatIsoDate(spool.createdAt)}",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }

    if (showColorView) {
        ColorPreviewDialog(
            hex = spool.colorHex,
            onDismiss = { showColorView = false },
        )
    }

    if (lockedNotice) {
        LockedNoticeDialog(
            spool = spool,
            reason = LockedNoticeReason.Watchlist,
            onDismiss = { lockedNotice = false },
        )
    }
}

/** Zeigt die Spulenfarbe groß und zentriert; Tippen daneben oder Zurück schließt. */
@Composable
private fun ColorPreviewDialog(
    hex: String,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            SpoolColorTile(
                hex = hex,
                size = 280.dp,
                shape = RoundedCornerShape(28.dp),
            )
        }
    }
}

/**
 * Große Farbkachel der Detailansicht: Spulenfarbe als gerundetes Quadrat.
 */
@Composable
private fun SpoolColorTile(
    hex: String,
    size: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    onClick: (() -> Unit)? = null,
) {
    val colors = parseHexColors(hex)
    val transparent = colors.any { it.alpha < 1f }
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(
                if (transparent) {
                    Modifier.alphaCheckerboard()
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
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                shape = shape,
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        onClickLabel = "Farbe groß anzeigen",
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
    )
}

/**
 * Info-Karte für die Detailansicht. In einer Nur-Lese-Tabelle werden Zeilen
 * ohne Wert ausgeblendet; eine Karte ohne sichtbare Zeilen entfällt ganz.
 */
@Composable
private fun DetailInfoCard(
    title: String,
    readOnly: Boolean,
    rows: List<Pair<String, String>>,
    action: (@Composable () -> Unit)? = null,
) {
    val visible = if (readOnly) {
        rows.filter { (_, value) -> value.isNotBlank() && value != "–" }
    } else {
        rows
    }
    if (visible.isEmpty()) return
    InfoCard(title = title, action = action) {
        visible.forEach { (label, value) -> InfoRow(label, value) }
    }
}

@Composable
private fun InfoCard(
    title: String,
    action: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(0.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                action?.invoke()
            }
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
internal fun WeightDialog(
    spool: Spool,
    knownLocations: List<String> = emptyList(),
    knownShelves: List<String> = emptyList(),
    knownCompartments: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (
        measured: String,
        location: String,
        shelf: String,
        compartment: String,
        spoolWeight: String,
    ) -> Unit,
    onDelete: () -> Unit = {},
    inWatchlist: Boolean = false,
    locked: Boolean = false,
    onToggleWatchlist: () -> Unit = {},
    onToggleLocked: ((Boolean) -> Unit)? = null,
    showWatchlist: Boolean = true,
    quickChange: Boolean = false,
) {
    var measured by remember { mutableStateOf(spool.measuredWeight?.toString().orEmpty()) }
    var measuredFocused by remember { mutableStateOf(false) }
    // Bei einem Refill (Leerspule 0 g) wird das Gewicht der Leerspule, auf die
    // das Filament beim Anbruch gesetzt wird, zusätzlich erfasst.
    var emptySpool by remember {
        mutableStateOf(
            spool.spoolWeight?.takeIf { it > 0 }?.toString().orEmpty(),
        )
    }
    var location by remember { mutableStateOf(spool.location) }
    var shelf by remember { mutableStateOf(spool.shelf) }
    var compartment by remember { mutableStateOf(spool.compartment) }
    var lockedNotice by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<WeightCheck?>(null) }

    val isRefill = spool.spoolWeight == 0
    val enteredSpool = emptySpool.trim().toIntOrNull()
    val parsed = measured.trim().toIntOrNull()
    val effectiveSpoolWeight = if (isRefill) enteredSpool ?: 0 else spool.spoolWeight
    val rest = parsed?.let { m ->
        effectiveSpoolWeight?.let { s -> (m - s).coerceAtLeast(0) }
    }
    // Für die Plausibilitätsprüfung zählt bei einem Refill das eingegebene
    // Leerspulengewicht, damit die volle Spule richtig berechnet wird.
    val checkSpool = if (isRefill && enteredSpool != null) {
        spool.copy(spoolWeight = enteredSpool)
    } else {
        spool
    }

    fun save() {
        onSave(
            measured.trim(),
            location.trim(),
            shelf.trim(),
            compartment.trim(),
            if (isRefill) emptySpool.trim() else "",
        )
    }

    Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
        GlassDialogSurface {
            Column(
                modifier = Modifier
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 22.dp),
            ) {
                Text(
                    text = if (quickChange) "Schnelländerung" else "Gewicht erfassen",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ColorSwatch(spool.colorHex, size = 38.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${spool.id} · ${spool.displayName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Bisher ${formatGrams(spool.measuredWeight)} · " +
                                "Rest ${formatGrams(spool.remaining)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (quickChange &&
                        (showWatchlist || onToggleLocked != null || locked)
                    ) {
                        Spacer(Modifier.width(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (showWatchlist) {
                                IconButton(
                                    onClick = {
                                        val adding = !inWatchlist
                                        onToggleWatchlist()
                                        if (adding && spool.locked) lockedNotice = true
                                    },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = if (inWatchlist) {
                                            Icons.Default.Bookmark
                                        } else {
                                            Icons.Default.BookmarkBorder
                                        },
                                        contentDescription = if (inWatchlist) {
                                            "Von der Merkliste entfernen"
                                        } else {
                                            "Zur Merkliste hinzufügen"
                                        },
                                        tint = if (inWatchlist) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                            }
                            if (onToggleLocked != null) {
                                IconButton(
                                    onClick = { onToggleLocked(!locked) },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = if (locked) {
                                            Icons.Default.Lock
                                        } else {
                                            Icons.Default.LockOpen
                                        },
                                        contentDescription = if (locked) {
                                            "Sperre aufheben"
                                        } else {
                                            "Spule sperren"
                                        },
                                        tint = if (locked) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                            } else if (locked) {
                                Box(
                                    modifier = Modifier.size(36.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Default.Lock,
                                        contentDescription = "Gesperrt",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                if (spool.printer.isNotBlank() || spool.printerSlot.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Default.Print,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Eingelegt in ${spool.printerLine()}. " +
                                "Nach dem Wiegen ggf. Druckerzuordnung prüfen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = measured,
                    onValueChange = { measured = it.filter(Char::isDigit) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focus ->
                            // Beim Antippen den alten Messwert leeren, damit
                            // direkt der neue Wert getippt werden kann.
                            if (focus.isFocused && !measuredFocused) measured = ""
                            measuredFocused = focus.isFocused
                        },
                    label = { Text("Messwert (g)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                if (isRefill) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = emptySpool,
                        onValueChange = { emptySpool = it.filter(Char::isDigit) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Leerspule (g) hinzufügen") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (spool.spoolWeight == null) {
                    Text(
                        text = "Für diese Spule ist noch keine leere Spule hinterlegt.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Text(
                        text = "Bitte zuerst in den Spulendaten ergänzen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    val spoolLabel = when {
                        isRefill && enteredSpool != null -> "Leerspule $enteredSpool g"
                        isRefill -> "Refill (ohne Spule)"
                        else -> "Leere Spule ${spool.spoolWeight} g"
                    }
                    Text(
                        text = if (rest != null) {
                            "$spoolLabel · neuer Rest $rest g"
                        } else {
                            spoolLabel
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (quickChange) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Lagerort",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(8.dp))
                    SuggestField(
                        value = location,
                        onValueChange = { location = it },
                        options = knownLocations,
                        label = "Ort",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SuggestField(
                            value = shelf,
                            onValueChange = { shelf = it },
                            options = knownShelves,
                            label = "Regal",
                            modifier = Modifier.weight(1f),
                        )
                        SuggestField(
                            value = compartment,
                            onValueChange = { compartment = it },
                            options = knownCompartments,
                            label = "Fach",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Abbrechen")
                    }
                    Button(
                        onClick = {
                            when (val result = checkMeasuredWeight(checkSpool, parsed)) {
                                WeightCheck.Delete, is WeightCheck.Warn ->
                                    pendingAction = result
                                else -> save()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Speichern")
                    }
                }
            }
        }
    }

    val action = pendingAction
    if (action != null) {
        WeightCheckDialog(
            spool = checkSpool,
            measured = parsed ?: 0,
            action = action,
            onDismiss = { pendingAction = null },
            onConfirm = {
                pendingAction = null
                if (action is WeightCheck.Delete) onDelete() else save()
            },
        )
    }

    if (lockedNotice) {
        LockedNoticeDialog(
            spool = spool,
            reason = LockedNoticeReason.Watchlist,
            onDismiss = { lockedNotice = false },
        )
    }
}

/** Drucker und Slot/AMS einer Spule festlegen. */
@Composable
private fun PrinterDialog(
    printer: String,
    slot: String,
    knownPrinters: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (printer: String, slot: String) -> Unit,
) {
    var printerText by remember { mutableStateOf(printer) }
    var slotText by remember { mutableStateOf(slot) }
    var printerWasFocused by remember { mutableStateOf(false) }
    var slotWasFocused by remember { mutableStateOf(false) }
    Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
        GlassDialogSurface {
            Column(
                modifier = Modifier
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 22.dp),
            ) {
                Text(
                    text = "Druckerzuordnung",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Leer lassen, wenn die Spule im Lager liegt.",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = printerText,
                    onValueChange = { printerText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focus ->
                            if (focus.isFocused && !printerWasFocused) printerText = ""
                            printerWasFocused = focus.isFocused
                        },
                    label = { Text("Drucker") },
                    placeholder = { Text("z. B. P1S, X1C, Labor") },
                    singleLine = true,
                )
                if (knownPrinters.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        knownPrinters.forEach { known ->
                            GlassFilterChip(
                                selected = printerText.equals(known, ignoreCase = true),
                                onClick = { printerText = known },
                                label = { Text(known) },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = slotText,
                    onValueChange = { slotText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focus ->
                            if (focus.isFocused && !slotWasFocused) slotText = ""
                            slotWasFocused = focus.isFocused
                        },
                    label = { Text("Slot / AMS") },
                    placeholder = { Text("z. B. AMS 1, Fach 2") },
                    singleLine = true,
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Abbrechen")
                    }
                    Button(
                        onClick = { onSave(printerText.trim(), slotText.trim()) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Speichern")
                    }
                }
            }
        }
    }
}

/** Notiz einer Spule direkt in den Details bearbeiten. */
@Composable
private fun NoteDialog(
    note: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember { mutableStateOf(note) }
    Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
        GlassDialogSurface {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
            ) {
                Text(
                    text = "Notiz bearbeiten",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Notiz") },
                    placeholder = { Text("z. B. trocken lagern, Rest für Testdruck") },
                    minLines = 3,
                    maxLines = 6,
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Abbrechen")
                    }
                    Button(
                        onClick = { onSave(text.trim()) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Speichern")
                    }
                }
            }
        }
    }
}

@Composable
private fun MissingState(
    onRefresh: () -> Unit,
    onCreate: () -> Unit,
    canCreate: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Spule nicht gefunden",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Die ID steht nicht in der Tabelle. Vielleicht wurde sie noch nicht angelegt.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (canCreate) {
                Button(onClick = onCreate) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Neu anlegen")
                }
            }
            TextButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Erneut laden")
            }
        }
    }
}
