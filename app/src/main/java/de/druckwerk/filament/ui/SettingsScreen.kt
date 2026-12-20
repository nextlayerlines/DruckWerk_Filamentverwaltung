package de.druckwerk.filament.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import de.druckwerk.filament.R
import de.druckwerk.filament.UiState
import de.druckwerk.filament.data.AppBackup
import de.druckwerk.filament.data.CsvExport
import de.druckwerk.filament.data.CsvSpool
import de.druckwerk.filament.data.SheetInventoryRepository
import de.druckwerk.filament.data.SecretGenerator
import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.data.SpoolSort
import de.druckwerk.filament.data.StartView
import de.druckwerk.filament.data.TableProfile
import de.druckwerk.filament.data.ThemeDesign
import de.druckwerk.filament.data.ThemeMode
import de.druckwerk.filament.data.UpdateCheckResult
import de.druckwerk.filament.data.UiTextScale
import de.druckwerk.filament.data.friendlyMessage
import de.druckwerk.filament.ui.theme.themeSwatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Übersicht der Einstellungen mit Verweisen auf die Unterseiten. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: UiState,
    themeMode: ThemeMode,
    themeDesign: ThemeDesign,
    startView: StartView,
    onBack: () -> Unit,
    onTables: () -> Unit,
    onAppearance: () -> Unit,
    onFeatures: () -> Unit = {},
    onBackup: () -> Unit = {},
    onDrying: () -> Unit = {},
    onUpdates: () -> Unit = {},
    uiTextScalePercent: Int = UiTextScale.DEFAULT_PERCENT,
) {
    val activeName = state.activeProfile?.name.orEmpty()
    val tableSummary = buildString {
        if (state.profiles.size == 1) {
            append("1 Tabelle")
        } else {
            append("${state.profiles.size} Tabellen")
        }
        if (activeName.isNotBlank()) append(" · aktiv: $activeName")
    }
    val appearanceSummary = buildString {
        append(themeDesign.label)
        append(" · ")
        append(
            when (themeMode) {
                ThemeMode.SYSTEM -> "System"
                ThemeMode.LIGHT -> "Hell"
                ThemeMode.DARK -> "Dunkel"
            },
        )
        append(" · Start: ")
        append(if (startView == StartView.GRID) "Farbkarten" else "Liste")
        if (uiTextScalePercent != UiTextScale.DEFAULT_PERCENT) {
            append(" · Schrift ")
            append(UiTextScale.label(uiTextScalePercent))
        }
    }
    val readOnly = state.readOnly
    val context = LocalContext.current
    val featuresSummary = buildList {
        if (state.detailSwipe) add("Wischen")
        if (!readOnly && state.showShoppingList) add("Einkaufsliste")
        if (state.showWatchlist) add("Merkliste")
        if (state.globalSearchEnabled) add("Globale Suche")
        if (!readOnly && state.showInventory) add("Inventur")
        if (!readOnly && state.showPrinters) add("Eingelegt")
        if (!readOnly && state.showStats) add("Statistik")
        if (state.groupSameSpoolsReadOnly) add("Gleiche Spulen")
        if (!readOnly && state.groupSameSpoolsWrite) add("Gleiche Spulen (schreibbar)")
    }.joinToString(" · ").ifBlank { "Alle Funktionen aus" }
    val dryingSummary = buildString {
        append(if (state.dryingReminder) "Erinnerung an" else "Erinnerung aus")
        append(" · PLA ${state.dryingIntervals.pla} T · ")
        append("PETG ${state.dryingIntervals.petg} T")
    }
    val updateSummary = when (val result = state.updateResult) {
        is UpdateCheckResult.UpdateAvailable -> "Version ${result.latestVersion} verfügbar"
        is UpdateCheckResult.UpToDate -> "Aktuell · Version ${result.currentVersion}"
        is UpdateCheckResult.Failed -> "Prüfung nicht möglich"
        null -> if (state.updateCheckEnabled) {
            "Automatisch und manuell prüfen"
        } else {
            "Manuell möglich · Automatik aus"
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
                title = { Text("Einstellungen") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Zurück")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 16.dp + LocalBottomBarInset.current,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Image(
                    painter = painterResource(R.drawable.logo_nextlayer),
                    contentDescription = "NextLayerLines DruckWerk FilamentVerwaltung",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                        .padding(horizontal = 24.dp, vertical = 4.dp),
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.tint(
                        color = MaterialTheme.colorScheme.primary,
                        blendMode = BlendMode.SrcIn,
                    ),
                )
            }

            item {
                SettingsEntry(
                    icon = Icons.Default.Storage,
                    title = "Tabellen",
                    subtitle = tableSummary,
                    onClick = onTables,
                )
            }

            item {
                SettingsEntry(
                    icon = Icons.Default.Palette,
                    title = "Darstellung",
                    subtitle = appearanceSummary,
                    onClick = onAppearance,
                )
            }

            item {
                SettingsEntry(
                    icon = Icons.Default.Build,
                    title = "Funktionen",
                    subtitle = featuresSummary,
                    onClick = onFeatures,
                )
            }

            if (!readOnly) {
                item {
                    SettingsEntry(
                        icon = ImageVector.vectorResource(R.drawable.ic_tumble_dryer),
                        title = "Trocknung",
                        subtitle = dryingSummary,
                        onClick = onDrying,
                    )
                }
            }

            item {
                SettingsEntry(
                    icon = Icons.Default.SystemUpdate,
                    title = "Updates",
                    subtitle = updateSummary,
                    onClick = onUpdates,
                )
            }

            item {
                SettingsEntry(
                    icon = Icons.Default.Save,
                    title = "Sicherung",
                    subtitle = "Tabellen und Einstellungen als Datei sichern oder wiederherstellen",
                    onClick = onBackup,
                )
            }

            item {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 8.dp),
                ) {
                    // Beide Buttons sind immer gleich breit. Nebeneinander,
                    // sobald genug Platz ist; auf schmalen Geräten untereinander.
                    if (maxWidth >= 340.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            LinkLogoButton(
                                url = "https://buymeacoffee.com/nextlayerlines",
                                logo = R.drawable.bmc_logo,
                                contentDescription = "Buy me a coffee",
                                modifier = Modifier.weight(1f),
                            )
                            LinkLogoButton(
                                url = "https://makerworld.com/de/@NextLayerLines",
                                logo = R.drawable.makerworld_logo,
                                contentDescription = "MakerWorld",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            LinkLogoButton(
                                url = "https://buymeacoffee.com/nextlayerlines",
                                logo = R.drawable.bmc_logo,
                                contentDescription = "Buy me a coffee",
                                modifier = Modifier.fillMaxWidth(),
                            )
                            LinkLogoButton(
                                url = "https://makerworld.com/de/@NextLayerLines",
                                logo = R.drawable.makerworld_logo,
                                contentDescription = "MakerWorld",
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

/** Zentrierter Button mit Logo, der einen Link im Browser öffnet. */
@Composable
private fun LinkLogoButton(
    url: String,
    logo: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val logoPainter = painterResource(logo)
    // Breite aus Höhe und Seitenverhältnis ableiten, damit das Logo die
    // volle Höhe füllt und nicht durch seine intrinsische Breite begrenzt wird.
    val intrinsic = logoPainter.intrinsicSize
    val aspectRatio = if (
        intrinsic.width.isFinite() && intrinsic.height.isFinite() &&
        intrinsic.width > 0f && intrinsic.height > 0f
    ) {
        intrinsic.width / intrinsic.height
    } else {
        1f
    }
    val logoHeight = 26.dp
    Button(
        modifier = modifier,
        onClick = {
            runCatching {
                context.startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse(url),
                    ),
                )
            }
        },
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFFFF8E7),
            contentColor = Color(0xFF0D0C22),
        ),
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(
            horizontal = 22.dp,
            vertical = 12.dp,
        ),
    ) {
        Image(
            painter = logoPainter,
            contentDescription = contentDescription,
            modifier = Modifier
                .height(logoHeight)
                .width(logoHeight * aspectRatio),
            contentScale = ContentScale.Fit,
        )
    }
}

@Composable
private fun SettingsEntry(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        contentPadding = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Unterseite: Einrichtung, Tabelle(n) und je Tabelle die Bereiche Daten,
 * Vorbereiten und CSV. Die Tabellen lassen sich aufklappen, ohne die aktive
 * Tabelle zu wechseln.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TableSettingsScreen(
    state: UiState,
    onBack: () -> Unit,
    onSaveProfile: (id: String, name: String, endpoint: String, secret: String) -> Unit,
    onTestProfile: (TableProfile, String, String) -> Unit,
    onPrepareProfile: (TableProfile) -> Unit,
    onAddProfile: () -> Unit,
    onSelectProfile: (String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onAddSheetProfile: (name: String, url: String) -> Unit,
    onUpdateSheetProfile: (id: String, name: String, url: String) -> Unit,
    onTestSheetProfile: (TableProfile, String) -> Unit,
    onClearTest: () -> Unit,
    onLoadViewConfig: (TableProfile) -> Unit,
    onSaveViewConfig: (TableProfile, List<String>) -> Unit,
    onCloseViewConfig: () -> Unit,
    onImportFor: (String, List<CsvSpool>) -> Unit,
    onLoadSpools: suspend (String) -> List<Spool>,
    onMessage: (String) -> Unit,
) {
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }
    var prepareProfile by remember { mutableStateOf<TableProfile?>(null) }
    var csvProfile by remember { mutableStateOf<TableProfile?>(null) }
    var viewConfigProfile by remember { mutableStateOf<TableProfile?>(null) }
    var profileToDelete by remember { mutableStateOf<TableProfile?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)
    val writableProfiles = state.profiles.filterNot { it.readOnly }
    val readOnlyProfiles = state.profiles.filter { it.readOnly }
    val expandedIndex = expandedId?.let { id ->
        val writable = writableProfiles.indexOfFirst { it.id == id }
        if (writable >= 0) {
            2 + writable
        } else {
            val readOnly = readOnlyProfiles.indexOfFirst { it.id == id }
            if (readOnly >= 0) 2 + writableProfiles.size + 1 + readOnly else null
        }
    }

    // Beim Öffnen der Tastatur die ganze aufgeklappte Karte in den Blick
    // holen. Sonst scrollt die Liste nur bis zum angetippten Feld und die
    // übrigen Felder sowie Schaltflächen liegen hinter der Tastatur.
    LaunchedEffect(imeBottom, expandedIndex) {
        if (imeBottom > 0 && expandedIndex != null) {
            // Erst scrollen, wenn die Tastatur ihre Endhöhe erreicht hat.
            delay(120)
            listState.animateScrollToItem(expandedIndex)
        }
    }

    // Neu angelegte Tabellen direkt aufklappen.
    var knownIds by remember { mutableStateOf(state.profiles.map { it.id }.toSet()) }
    LaunchedEffect(state.profiles) {
        val ids = state.profiles.map { it.id }.toSet()
        val added = ids - knownIds
        if (added.size == 1) expandedId = added.first()
        knownIds = ids
    }

    prepareProfile?.let { profile ->
        Dialog(
            onDismissRequest = { prepareProfile = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            GlassDialogSurface {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Tabelle vorbereiten?",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "In der Tabelle „${profile.name}“ werden Titel und " +
                            "Kopfzeile in Zeile 2 angelegt und eine Leseansicht für " +
                            "Nur-Lese-Links eingerichtet. Die Datentabelle wird dabei " +
                            "ausgeblendet. Vorhandene Daten werden nicht verändert. " +
                            "Ist bereits eine Kopfzeile vorhanden, werden fehlende " +
                            "Spalten ergänzt.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { prepareProfile = null },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Abbrechen")
                        }
                        Button(
                            onClick = {
                                prepareProfile = null
                                onPrepareProfile(profile)
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Vorbereiten")
                        }
                    }
                }
            }
        }
    }

    profileToDelete?.let { profile ->
        Dialog(
            onDismissRequest = { profileToDelete = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            GlassDialogSurface {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Tabelle löschen?",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "„${profile.name}“ wird aus der App entfernt.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { profileToDelete = null },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Abbrechen")
                        }
                        Button(
                            onClick = {
                                onDeleteProfile(profile.id)
                                profileToDelete = null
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

    if (showAddSheet) {
        AddSheetLinkDialog(
            onDismiss = { showAddSheet = false },
            onAdd = { name, url ->
                showAddSheet = false
                onAddSheetProfile(name, url)
            },
        )
    }

    csvProfile?.let { profile ->
        CsvTableDialog(
            profile = profile,
            state = state,
            onDismiss = { csvProfile = null },
            onImport = { rows -> onImportFor(profile.id, rows) },
            onLoadSpools = onLoadSpools,
            onMessage = onMessage,
        )
    }

    viewConfigProfile?.let { profile ->
        ViewColumnDialog(
            profile = profile,
            state = state,
            onDismiss = {
                viewConfigProfile = null
                onCloseViewConfig()
            },
            onReload = { onLoadViewConfig(profile) },
            onSave = { hidden -> onSaveViewConfig(profile, hidden) },
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
                title = { Text("Tabellen") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Zurück")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Einrichtung in Kurzform",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(8.dp))
                        listOf(
                            "1. Google-Sheet öffnen → Erweiterungen → Apps Script.",
                            "2. Code aus apps-script/Code.gs einfügen und SECRET ändern.",
                            "3. Bereitstellen → Neue Bereitstellung → Web-App.",
                            "4. Ausführen als: Ich · Zugriff: Jeder.",
                            "5. Die /exec-URL je Tabelle unter „Daten“ eintragen und testen.",
                            "6. Für ein neues Sheet: „Tabelle vorbereiten“ antippen.",
                        ).forEach { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(vertical = 2.dp),
                            )
                        }
                    }
                }
            }

            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tabellen",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Verbundene Tabellen für Lager und Standorte. " +
                                        "Die aktive Tabelle erscheint in der Übersicht.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            OutlinedIconButton(
                                onClick = onAddProfile,
                                colors = IconButtonDefaults.outlinedIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.35f),
                                ),
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Neue Tabelle",
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        state.profiles.filterNot { it.readOnly }.forEach { profile ->
                            Spacer(Modifier.height(12.dp))
                            TableCard(
                                profile = profile,
                                active = profile.id == state.activeProfileId,
                                expanded = expandedId == profile.id,
                                canDelete = state.profiles.size > 1,
                                busy = state.testing || state.preparing,
                                running = (state.testing || state.preparing) &&
                                    state.testProfileId == profile.id,
                                testResult = state.testResult
                                    ?.takeIf { state.testProfileId == profile.id },
                                onToggle = {
                                    expandedId = if (expandedId == profile.id) null else profile.id
                                },
                                onSelect = { onSelectProfile(profile.id) },
                                onDelete = { profileToDelete = profile },
                                onSave = { name, endpoint, secret ->
                                    onSaveProfile(profile.id, name, endpoint, secret)
                                },
                                onTest = { endpoint, secret ->
                                    onTestProfile(profile, endpoint, secret)
                                },
                                onPrepare = { prepareProfile = profile },
                                onViewConfig = {
                                    viewConfigProfile = profile
                                    onLoadViewConfig(profile)
                                },
                                onCsv = { csvProfile = profile },
                                onClearTest = onClearTest,
                            )
                        }
                    }
                }
            }

            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Nur-Lese-Links",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Schreibgeschützte Ansichten zum Teilen. " +
                                        "Sie lassen sich nur lesen und nicht bearbeiten.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            OutlinedIconButton(
                                onClick = { showAddSheet = true },
                                colors = IconButtonDefaults.outlinedIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.35f),
                                ),
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Nur-Lese-Link hinzufügen",
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        state.profiles.filter { it.readOnly }.forEach { profile ->
                            Spacer(Modifier.height(12.dp))
                            ReadOnlyTableCard(
                                profile = profile,
                                active = profile.id == state.activeProfileId,
                                expanded = expandedId == profile.id,
                                canDelete = state.profiles.size > 1,
                                busy = state.testing || state.preparing,
                                running = state.testing && state.testProfileId == profile.id,
                                testResult = state.testResult
                                    ?.takeIf { state.testProfileId == profile.id },
                                onToggle = {
                                    expandedId = if (expandedId == profile.id) null else profile.id
                                },
                                onSelect = { onSelectProfile(profile.id) },
                                onDelete = { profileToDelete = profile },
                                onSave = { name, url ->
                                    onUpdateSheetProfile(profile.id, name, url)
                                },
                                onTest = { url -> onTestSheetProfile(profile, url) },
                                onClearTest = onClearTest,
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun TableCard(
    profile: TableProfile,
    active: Boolean,
    expanded: Boolean,
    canDelete: Boolean,
    busy: Boolean,
    running: Boolean,
    testResult: String?,
    onToggle: () -> Unit,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    onSave: (name: String, endpoint: String, secret: String) -> Unit,
    onTest: (endpoint: String, secret: String) -> Unit,
    onPrepare: () -> Unit,
    onViewConfig: () -> Unit,
    onCsv: () -> Unit,
    onClearTest: () -> Unit,
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(0.dp),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = active,
                    onClick = onSelect,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            active -> "Aktiv · in der Übersicht sichtbar"
                            profile.endpoint.isBlank() || profile.secret.isBlank() ->
                                "Noch nicht eingerichtet"
                            else -> "Bereit"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Tabelle löschen",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Zuklappen" else "Aufklappen",
                )
            }

            if (expanded) {
                HorizontalDivider()
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (running) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    testResult?.let { result ->
                        TestResultCard(result = result, onClear = onClearTest)
                    }
                    TableDataSection(
                        profile = profile,
                        busy = busy,
                        onSave = onSave,
                        onTest = onTest,
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    TablePrepareSection(
                        profile = profile,
                        busy = busy,
                        onPrepare = onPrepare,
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    TableViewModelSection(
                        profile = profile,
                        busy = busy,
                        onOpen = onViewConfig,
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    TableCsvSection(
                        profile = profile,
                        busy = busy,
                        onCsv = onCsv,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadOnlyTableCard(
    profile: TableProfile,
    active: Boolean,
    expanded: Boolean,
    canDelete: Boolean,
    busy: Boolean,
    running: Boolean,
    testResult: String?,
    onToggle: () -> Unit,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    onSave: (name: String, url: String) -> Unit,
    onTest: (url: String) -> Unit,
    onClearTest: () -> Unit,
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(0.dp),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = active,
                    onClick = onSelect,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (active) {
                            "Aktiv · nur lesbar"
                        } else {
                            "Nur lesbar"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Nur-Lese-Link entfernen",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Zuklappen" else "Aufklappen",
                )
            }

            if (expanded) {
                HorizontalDivider()
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (running) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    testResult?.let { result ->
                        TestResultCard(result = result, onClear = onClearTest)
                    }
                    var name by rememberSaveable(profile.id) { mutableStateOf(profile.name) }
                    var url by rememberSaveable(profile.id) { mutableStateOf(profile.sheetUrl) }

                    Text(
                        text = "Nur-Lese-Link",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Name der Tabelle") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it.trim() },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Google-Sheet-Link") },
                        placeholder = {
                            Text("https://docs.google.com/spreadsheets/d/…/edit?usp=sharing")
                        },
                        singleLine = false,
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onTest(url) },
                            enabled = !busy && url.isNotBlank(),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Link testen")
                        }
                        OutlinedButton(
                            onClick = { onSave(name, url) },
                            enabled = !busy && name.isNotBlank() && url.isNotBlank(),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Speichern")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddSheetLinkDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, url: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    val valid = SheetInventoryRepository.spreadsheetId(url) != null

    Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
        GlassDialogSurface {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Nur-Lese-Link hinzufügen",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Name der Tabelle") },
                    placeholder = { Text("z. B. Freigegebene Tabelle") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it.trim() },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Google-Sheet-Link") },
                    placeholder = {
                        Text("https://docs.google.com/spreadsheets/d/…/edit?usp=sharing")
                    },
                    singleLine = false,
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                )
                if (url.isNotBlank() && !valid) {
                    Text(
                        text = "Der Link enthält keine gültige Google-Sheet-ID.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Abbrechen")
                    }
                    Button(
                        onClick = { onAdd(name.ifBlank { "Freigegebene Tabelle" }, url) },
                        enabled = valid,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Hinzufügen")
                    }
                }
            }
        }
    }
}

@Composable
private fun TestResultCard(result: String, onClear: () -> Unit) {
    val isError = result.contains("Fehler")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(
                tint = if (isError) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
                tintAlpha = 0.5f,
            )
            .padding(12.dp),
    ) {
        Text(
            text = result,
            style = MaterialTheme.typography.bodySmall,
            color = if (isError) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
        )
        Spacer(Modifier.height(6.dp))
        OutlinedButton(onClick = onClear) {
            Text("Ausblenden")
        }
    }
}

@Composable
private fun TableDataSection(
    profile: TableProfile,
    busy: Boolean,
    onSave: (name: String, endpoint: String, secret: String) -> Unit,
    onTest: (endpoint: String, secret: String) -> Unit,
) {
    var name by rememberSaveable(profile.id) { mutableStateOf(profile.name) }
    var endpoint by rememberSaveable(profile.id) { mutableStateOf(profile.endpoint) }
    var secret by rememberSaveable(profile.id) { mutableStateOf(profile.secret) }
    var secretVisible by rememberSaveable(profile.id) { mutableStateOf(false) }
    var showSaved by rememberSaveable(profile.id) { mutableStateOf(false) }

    if (showSaved) {
        TableSavedDialog(
            name = name.trim().ifBlank { profile.name },
            onDismiss = { showSaved = false },
        )
    }

    Text(
        text = "Daten",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
    )
    Text(
        text = "Name, Web-App-URL und Secret dieser Tabelle.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Name der Tabelle") },
        placeholder = { Text("z. B. Werkstatt oder Lager") },
        singleLine = true,
    )
    OutlinedTextField(
        value = endpoint,
        onValueChange = { endpoint = it.trim() },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Web-App-URL (/exec)") },
        placeholder = { Text("https://script.google.com/macros/s/…/exec") },
        singleLine = false,
        maxLines = 3,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
    )
    OutlinedTextField(
        value = secret,
        onValueChange = { secret = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Secret") },
        singleLine = true,
        supportingText = {
            Text(
                "Erlaubt sind alle Zeichen. Empfohlen: Buchstaben, Ziffern und " +
                    "- _ . ~ (URL-sicher), z. B. 40 Zeichen.",
            )
        },
        visualTransformation = if (secretVisible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        trailingIcon = {
            IconButton(onClick = { secretVisible = !secretVisible }) {
                Icon(
                    imageVector = if (secretVisible) {
                        Icons.Default.VisibilityOff
                    } else {
                        Icons.Default.Visibility
                    },
                    contentDescription = if (secretVisible) {
                        "Secret verbergen"
                    } else {
                        "Secret anzeigen"
                    },
                )
            }
        },
    )
    OutlinedButton(
        onClick = {
            secret = SecretGenerator.generate()
            secretVisible = true
        },
        // Nur bei leerem Feld anbieten, damit ein vorhandenes Secret nicht
        // versehentlich überschrieben wird.
        enabled = !busy && secret.isBlank(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(
            Icons.Default.Refresh,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text("Secret erzeugen")
    }
    if (secret.isNotBlank()) {
        Text(
            text = "Zum Erzeugen eines neuen Secrets das Feld zuerst leeren.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val testEnabled = !busy && endpoint.isNotBlank()
    val saveEnabled = !busy && name.isNotBlank()
    val testContent: @Composable () -> Unit = {
        Text(
            text = "Verbindung testen",
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
    val saveContent: @Composable () -> Unit = {
        Icon(
            Icons.Default.Check,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(text = "Speichern", maxLines = 1, textAlign = TextAlign.Center)
    }
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val labelWidth = with(density) {
        measurer.measure(
            text = "Verbindung testen",
            style = MaterialTheme.typography.labelLarge,
        ).size.width.toDp()
    }
    BoxWithConstraints {
        // Nebeneinander nur, wenn der lange Button-Text samt Innenabstand in
        // eine Hälfte passt. Sonst untereinander, damit nichts umbricht.
        val stacked = (maxWidth - 8.dp) / 2 < labelWidth + 48.dp
        if (stacked) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { onTest(endpoint, secret) },
                    enabled = testEnabled,
                    modifier = Modifier.fillMaxWidth(),
                ) { testContent() }
                OutlinedButton(
                    onClick = {
                        onSave(name, endpoint, secret)
                        showSaved = true
                    },
                    enabled = saveEnabled,
                    modifier = Modifier.fillMaxWidth(),
                ) { saveContent() }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { onTest(endpoint, secret) },
                    enabled = testEnabled,
                    modifier = Modifier.weight(1f),
                ) { testContent() }
                OutlinedButton(
                    onClick = {
                        onSave(name, endpoint, secret)
                        showSaved = true
                    },
                    enabled = saveEnabled,
                    modifier = Modifier.weight(1f),
                ) { saveContent() }
            }
        }
    }
}

/** Bestätigung nach dem Speichern der Verbindungsdaten einer Tabelle. */
@Composable
private fun TableSavedDialog(
    name: String,
    onDismiss: () -> Unit,
) {
    Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
        GlassDialogSurface {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Tabelle gespeichert",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Die Verbindungsdaten für „$name“ sind gespeichert. " +
                        "Mit „Verbindung testen“ lässt sich die Tabelle direkt prüfen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("OK")
                }
            }
        }
    }
}

@Composable
private fun TablePrepareSection(
    profile: TableProfile,
    busy: Boolean,
    onPrepare: () -> Unit,
) {
    val configured = profile.endpoint.isNotBlank() && profile.secret.isNotBlank()
    Text(
        text = "Tabelle vorbereiten",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
    )
    Text(
        text = "Legt Titel und Kopfzeile in Zeile 2 an und richtet die Leseansicht " +
            "ein. Vorhandene Daten bleiben unberührt.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (!configured) {
        Text(
            text = "Zuerst die Verbindungsdaten oben speichern.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
    OutlinedButton(
        onClick = onPrepare,
        enabled = !busy && configured,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(
            Icons.Default.Build,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text("Tabelle vorbereiten")
    }
}

@Composable
private fun TableViewModelSection(
    profile: TableProfile,
    busy: Boolean,
    onOpen: () -> Unit,
) {
    val configured = profile.endpoint.isNotBlank() && profile.secret.isNotBlank()
    Text(
        text = "Leseansicht (VIEW)",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
    )
    Text(
        text = "Legt fest, welche Spalten im Blatt VIEW und damit im geteilten " +
            "Nur-Lese-Link sichtbar sind. Die Auswahl wird bei jedem Öffnen " +
            "frisch aus der Tabelle gelesen und nicht auf dem Gerät gespeichert.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (!configured) {
        Text(
            text = "Zuerst die Verbindungsdaten oben speichern.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
    OutlinedButton(
        onClick = onOpen,
        enabled = !busy && configured,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(
            Icons.Default.Visibility,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text("Spalten auswählen")
    }
}

@Composable
private fun ViewColumnDialog(
    profile: TableProfile,
    state: UiState,
    onDismiss: () -> Unit,
    onReload: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    val loading = state.viewConfigLoading || state.viewConfigProfileId != profile.id
    val saving = state.viewConfigSaving
    val columns = state.viewConfigColumns
    var hidden by remember(profile.id) { mutableStateOf<Set<String>>(emptySet()) }
    var initialized by remember(profile.id) { mutableStateOf(false) }

    // Aktuellen Stand aus dem Backend übernehmen, sobald er geladen ist.
    LaunchedEffect(profile.id, columns, loading) {
        if (!loading && !saving && state.viewConfigProfileId == profile.id) {
            hidden = columns.filter { it.hidden }.map { it.key }.toSet()
            initialized = true
        }
    }

    // Nach erfolgreichem Speichern den Dialog schließen; die Bestätigung
    // erscheint als Meldung. Beim nächsten Öffnen wird wieder frisch gelesen.
    LaunchedEffect(state.viewConfigSaved) {
        if (state.viewConfigSaved) onDismiss()
    }

    Dialog(
        onDismissRequest = { if (!saving) onDismiss() },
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
                    text = "Leseansicht (VIEW)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Abgeschaltete Spalten werden im Blatt VIEW ausgeblendet " +
                        "und sind auch im geteilten Nur-Lese-Link nicht enthalten. " +
                        "Mindestens eine Spalte bleibt sichtbar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))

                when {
                    loading -> {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    state.viewConfigError != null -> {
                        Text(
                            text = state.viewConfigError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        TextButton(onClick = onReload) {
                            Text("Erneut laden")
                        }
                    }
                    !state.viewConfigReady -> {
                        Text(
                            text = "Die Leseansicht ist noch nicht eingerichtet. " +
                                "Bitte zuerst „Tabelle vorbereiten“ ausführen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    else -> {
                        val visibleCount = columns.count { it.key !in hidden }
                        columns.forEach { column ->
                            val isVisible = column.key !in hidden
                            val isLastVisible = isVisible && visibleCount <= 1
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = column.title,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Switch(
                                    checked = isVisible,
                                    onCheckedChange = { checked ->
                                        if (!checked && visibleCount <= 1) {
                                            return@Switch
                                        }
                                        hidden = if (checked) {
                                            hidden - column.key
                                        } else {
                                            hidden + column.key
                                        }
                                    },
                                    enabled = !saving && !isLastVisible,
                                )
                            }
                        }
                    }
                }

                if (saving) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !saving,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Abbrechen")
                    }
                    Button(
                        onClick = {
                            onSave(columns.filter { it.key in hidden }.map { it.key })
                        },
                        enabled = !loading && !saving && state.viewConfigReady &&
                            initialized && columns.isNotEmpty(),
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
private fun TableCsvSection(
    profile: TableProfile,
    busy: Boolean,
    onCsv: () -> Unit,
) {
    Text(
        text = "CSV",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
    )
    Text(
        text = "Spulen in diese Tabelle importieren oder ihren Bestand exportieren.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    OutlinedButton(
        onClick = onCsv,
        enabled = !busy,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(
            Icons.Default.ImportExport,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text("CSV öffnen")
    }
}

@Composable
private fun CsvTableDialog(
    profile: TableProfile,
    state: UiState,
    onDismiss: () -> Unit,
    onImport: (List<CsvSpool>) -> Unit,
    onLoadSpools: suspend (String) -> List<Spool>,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }
    var loadingExport by remember { mutableStateOf(false) }
    var exportSpools by remember { mutableStateOf<List<Spool>?>(null) }
    val configured = profile.endpoint.isNotBlank() && profile.secret.isNotBlank()

    val importAction = rememberCsvImportAction(
        importing = state.importing,
        importDone = state.importDone,
        importTotal = state.importTotal,
        onImport = onImport,
    )

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        val rows = exportSpools
        exportSpools = null
        if (uri == null || rows == null) return@rememberLauncherForActivityResult
        scope.launch {
            exporting = true
            val problem = withContext(Dispatchers.IO) {
                runCatching {
                    val output = context.contentResolver.openOutputStream(uri)
                        ?: error("Datei konnte nicht geschrieben werden.")
                    output.use { stream ->
                        stream.write(CsvExport.encode(rows))
                    }
                    null
                }.getOrElse { it.message ?: "Unbekannter Fehler" }
            }
            exporting = false
            onMessage(
                if (problem == null) {
                    "CSV mit ${rows.size} Spulen aus „${profile.name}“ exportiert"
                } else {
                    "Export fehlgeschlagen: $problem"
                },
            )
        }
    }

    Dialog(
        onDismissRequest = {
            if (!exporting && !loadingExport && !state.importing) onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        GlassDialogSurface {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "CSV – ${profile.name}",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = if (profile.id == state.activeProfileId) {
                        "Diese Tabelle ist aktiv."
                    } else {
                        "Die Aktionen gelten nur für diese Tabelle. Die aktive " +
                            "Tabelle bleibt unverändert."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!configured) {
                    Text(
                        text = "Zuerst die Verbindungsdaten unter „Daten“ speichern.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = { importAction() },
                    enabled = configured && !state.importing && !exporting && !loadingExport,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Default.ImportExport,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("CSV importieren")
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            loadingExport = true
                            val rows = runCatching { onLoadSpools(profile.id) }
                                .onFailure {
                                    onMessage("Export fehlgeschlagen: ${it.friendlyMessage()}")
                                }
                                .getOrNull()
                            loadingExport = false
                            if (rows != null) {
                                if (rows.isEmpty()) {
                                    onMessage("Keine Spulen in „${profile.name}“ vorhanden")
                                } else {
                                    exportSpools = rows
                                    exportLauncher.launch(CsvExport.fileName())
                                }
                            }
                        }
                    },
                    enabled = configured && !state.importing && !exporting && !loadingExport,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (exporting || loadingExport) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            Icons.Default.ImportExport,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        when {
                            exporting -> "Export läuft …"
                            loadingExport -> "Tabelle wird geladen …"
                            else -> "CSV exportieren"
                        },
                    )
                }
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !exporting && !loadingExport && !state.importing,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Schließen")
                }
            }
        }
    }
}

/** Unterseite: Hell/Dunkel und Startansicht. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceSettingsScreen(
    themeMode: ThemeMode,
    themeDesign: ThemeDesign,
    startView: StartView,
    cardResetColumns: Int,
    spoolSort: SpoolSort,
    lowStockPercent: Int,
    textScalePercent: Int = UiTextScale.DEFAULT_PERCENT,
    onTextScaleChange: (Int) -> Unit = {},
    readOnly: Boolean = false,
    onBack: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onThemeDesignChange: (ThemeDesign) -> Unit,
    onStartViewChange: (StartView) -> Unit,
    onCardResetColumnsChange: (Int) -> Unit,
    onSpoolSortChange: (SpoolSort) -> Unit,
    onLowStockPercentChange: (Int) -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val darkPreview = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
                title = { Text("Darstellung") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Zurück")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Design",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Farbschema der App. Jedes Design hat einen hellen " +
                                "und einen dunklen Modus.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(12.dp))
                        ThemeDesign.entries.forEachIndexed { index, design ->
                            if (index > 0) Spacer(Modifier.height(10.dp))
                            DesignOption(
                                design = design,
                                selected = themeDesign == design,
                                darkPreview = darkPreview,
                                onClick = { onThemeDesignChange(design) },
                            )
                        }
                    }
                }
            }

            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Modus",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Hell, dunkel oder automatisch nach Systemeinstellung – " +
                                "gilt für alle Designs.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                GlassFilterChip(
                                    selected = themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                    label = {
                                        Text(
                                            when (mode) {
                                                ThemeMode.SYSTEM -> "System"
                                                ThemeMode.LIGHT -> "Hell"
                                                ThemeMode.DARK -> "Dunkel"
                                            },
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Schriftgröße",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Größe aller Texte in der App. 100 % entspricht der " +
                                "Systemschrift; die Systemeinstellung selbst bleibt unverändert.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onTextScaleChange(
                                        textScalePercent - UiTextScale.STEP_PERCENT,
                                    )
                                },
                                enabled = textScalePercent > UiTextScale.MIN_PERCENT,
                                contentPadding = PaddingValues(horizontal = 12.dp),
                            ) {
                                Icon(
                                    Icons.Default.Remove,
                                    contentDescription = "Kleiner",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                text = UiTextScale.label(textScalePercent),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = {
                                    onTextScaleChange(
                                        textScalePercent + UiTextScale.STEP_PERCENT,
                                    )
                                },
                                enabled = textScalePercent < UiTextScale.MAX_PERCENT,
                                contentPadding = PaddingValues(horizontal = 12.dp),
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Größer",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Vorschau: ABS+ · Weiß · 1000 g Rest",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (textScalePercent != UiTextScale.DEFAULT_PERCENT) {
                            Spacer(Modifier.height(4.dp))
                            TextButton(
                                onClick = { onTextScaleChange(UiTextScale.DEFAULT_PERCENT) },
                            ) {
                                Text("Auf 100 % zurücksetzen")
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Startansicht",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Womit die Übersicht nach dem Öffnen startet. " +
                                "Umschalten geht jederzeit oben rechts.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StartView.entries.forEach { view ->
                                GlassFilterChip(
                                    selected = startView == view,
                                    onClick = { onStartViewChange(view) },
                                    label = {
                                        Text(
                                            when (view) {
                                                StartView.LIST -> "Liste"
                                                StartView.GRID -> "Farbkarten"
                                            },
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Liste",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Reihenfolge der Spulen in der Listenansicht. " +
                                "„Restgewicht“ zeigt die leersten Spulen zuerst.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SpoolSort.entries.forEach { sort ->
                                GlassFilterChip(
                                    selected = spoolSort == sort,
                                    onClick = { onSpoolSortChange(sort) },
                                    label = {
                                        Text(
                                            when (sort) {
                                                SpoolSort.ID -> "Spool-ID"
                                                SpoolSort.REMAINING -> "Restgewicht"
                                                SpoolSort.NAME -> "Name"
                                            },
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (!readOnly) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Fast leer",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Ab welchem Restanteil eine Spule als fast leer gilt. " +
                                    "Wirkt auf den Filter und die Einkaufsliste.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(10, 20, 30).forEach { percent ->
                                    GlassFilterChip(
                                        selected = lowStockPercent == percent,
                                        onClick = { onLowStockPercentChange(percent) },
                                        label = { Text("$percent %") },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Farbkarten",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Kartengröße, auf die ein Doppel-Tipp in der " +
                                "Farbkarten-Ansicht zurücksetzt. Mit zwei Fingern " +
                                "lässt sich weiter zoomen.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Doppel-Tipp: $cardResetColumns Karten pro Zeile",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Slider(
                            value = cardResetColumns.toFloat(),
                            onValueChange = {
                                onCardResetColumnsChange(it.roundToInt())
                            },
                            valueRange = MIN_CARD_COLUMNS.toFloat()..MAX_CARD_COLUMNS.toFloat(),
                            steps = MAX_CARD_COLUMNS - MIN_CARD_COLUMNS - 1,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "größer",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "kleiner",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

/** Auswahlkarte eines Designs mit Vorschau der Leitfarben. */
@Composable
private fun DesignOption(
    design: ThemeDesign,
    selected: Boolean,
    darkPreview: Boolean,
    onClick: () -> Unit,
) {
    val swatch = themeSwatch(design, darkPreview)
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                },
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = null)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = design.label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = design.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ColorSwatch(swatch.background)
                    ColorSwatch(swatch.panel)
                    ColorSwatch(swatch.accent)
                }
            }
            if (selected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "ausgewählt",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

/** Kleines Farbfeld für die Design-Vorschau. */
@Composable
private fun ColorSwatch(color: Color) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(shape)
            .background(color)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
    )
}

/** Unterseite: Tabellen und Einstellungen als Datei sichern und einlesen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupSettingsScreen(
    onBack: () -> Unit,
    createBackup: () -> String,
    onRestore: (String) -> Boolean,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            val problem = withContext(Dispatchers.IO) {
                runCatching {
                    val output = context.contentResolver.openOutputStream(uri)
                        ?: error("Datei konnte nicht geschrieben werden.")
                    output.use { stream ->
                        stream.write(createBackup().toByteArray())
                    }
                    null
                }.getOrElse { it.message ?: "Unbekannter Fehler" }
            }
            busy = false
            onMessage(
                if (problem == null) {
                    "Sicherung gespeichert"
                } else {
                    "Sicherung fehlgeschlagen: $problem"
                },
            )
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.readBytes().decodeToString()
                    }
                }.getOrNull()
            }
            busy = false
            if (text == null) {
                onMessage("Sicherung konnte nicht gelesen werden")
            } else {
                pendingRestore = text
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
                title = { Text("Sicherung") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Zurück")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Was wird gesichert?",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Alle Tabellen mit Endpoint und Secret, die aktive " +
                                "Tabelle sowie Design, Startansicht, Sortierung, " +
                                "Statistik-Sichtbarkeit und Fast-leer-Schwelle.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Achtung: Die Secrets stehen im Klartext in der " +
                                "Datei. Sicherung deshalb nicht weitergeben.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Datei",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Sicherung erstellen speichert eine JSON-Datei an " +
                                "einem Ort deiner Wahl. Beim Einlesen werden die " +
                                "aktuellen Einstellungen ersetzt.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Button(
                            onClick = { exportLauncher.launch("druckwerk-sicherung.json") },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                Icons.Default.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Sicherung erstellen")
                        }
                        OutlinedButton(
                            onClick = {
                                importLauncher.launch(
                                    arrayOf("application/json", "text/plain", "text/*"),
                                )
                            },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                Icons.Default.ImportExport,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Sicherung einlesen")
                        }
                        if (busy) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    pendingRestore?.let { raw ->
        Dialog(
            onDismissRequest = { pendingRestore = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            GlassDialogSurface {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text = "Sicherung einlesen?",
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Die aktuellen Tabellen und Einstellungen werden " +
                            "ersetzt. Das lässt sich nicht rückgängig machen.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = { pendingRestore = null },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Abbrechen")
                        }
                        Button(
                            onClick = {
                                val ok = onRestore(raw)
                                pendingRestore = null
                                onMessage(
                                    if (ok) {
                                        "Sicherung eingelesen"
                                    } else {
                                        "Sicherung ist ungültig oder zu neu"
                                    },
                                )
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Einlesen")
                        }
                    }
                }
            }
        }
    }
}
