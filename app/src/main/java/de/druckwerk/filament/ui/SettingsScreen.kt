package de.druckwerk.filament.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.druckwerk.filament.R
import de.druckwerk.filament.UiState
import de.druckwerk.filament.data.CsvExport
import de.druckwerk.filament.data.CsvSpool
import de.druckwerk.filament.data.StartView
import de.druckwerk.filament.data.TableProfile
import de.druckwerk.filament.data.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Übersicht der Einstellungen mit Verweisen auf die Unterseiten. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: UiState,
    themeMode: ThemeMode,
    startView: StartView,
    onBack: () -> Unit,
    onTables: () -> Unit,
    onData: () -> Unit,
    onAppearance: () -> Unit,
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
        append(
            when (themeMode) {
                ThemeMode.SYSTEM -> "System"
                ThemeMode.LIGHT -> "Hell"
                ThemeMode.DARK -> "Dunkel"
            },
        )
        append(" · Start: ")
        append(if (startView == StartView.GRID) "Farbkarten" else "Liste")
    }

    Scaffold(
        topBar = {
            TopAppBar(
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
            contentPadding = PaddingValues(16.dp),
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
                    icon = Icons.Default.ImportExport,
                    title = "Daten",
                    subtitle = "CSV importieren und exportieren",
                    onClick = onData,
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

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SettingsEntry(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        ),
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

/** Unterseite: Tabellen, Verbindung und Einrichtung. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TableSettingsScreen(
    state: UiState,
    onBack: () -> Unit,
    onSave: (name: String, endpoint: String, secret: String) -> Unit,
    onTest: (endpoint: String, secret: String) -> Unit,
    onPrepare: (endpoint: String, secret: String) -> Unit,
    onAddProfile: () -> Unit,
    onSelectProfile: (String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onClearTest: () -> Unit,
) {
    val activeProfile = state.activeProfile
    var name by rememberSaveable(state.activeProfileId) {
        mutableStateOf(activeProfile?.name.orEmpty())
    }
    var endpoint by rememberSaveable(state.activeProfileId) {
        mutableStateOf(activeProfile?.endpoint.orEmpty())
    }
    var secret by rememberSaveable(state.activeProfileId) {
        mutableStateOf(activeProfile?.secret.orEmpty())
    }
    var secretVisible by rememberSaveable { mutableStateOf(false) }
    var showPrepareConfirm by rememberSaveable { mutableStateOf(false) }
    var profileToDelete by remember { mutableStateOf<TableProfile?>(null) }

    if (showPrepareConfirm) {
        AlertDialog(
            onDismissRequest = { showPrepareConfirm = false },
            title = { Text("Leere Tabelle vorbereiten?") },
            text = {
                Text(
                    "Im verbundenen Google-Sheet werden ein Titel und die Kopfzeile " +
                        "mit allen benötigten Spalten in Zeile 2 angelegt. Vorhandene Daten " +
                        "werden nicht verändert. Ist bereits eine Kopfzeile vorhanden, " +
                        "passiert nichts.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPrepareConfirm = false
                        onPrepare(endpoint, secret)
                    },
                ) {
                    Text("Vorbereiten")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPrepareConfirm = false }) {
                    Text("Abbrechen")
                }
            },
        )
    }

    profileToDelete?.let { profile ->
        AlertDialog(
            onDismissRequest = { profileToDelete = null },
            title = { Text("Tabelle löschen?") },
            text = {
                Text(
                    "„${profile.name}“ wird aus der App entfernt. " +
                        "Die Google-Tabelle selbst bleibt unverändert.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProfile(profile.id)
                        profileToDelete = null
                    },
                ) {
                    Text("Löschen")
                }
            },
            dismissButton = {
                TextButton(onClick = { profileToDelete = null }) {
                    Text("Abbrechen")
                }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (state.testing || state.preparing) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    ),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Tabellen",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = onAddProfile) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Tabelle hinzufügen",
                                )
                            }
                        }
                        Text(
                            text = "Mit + eine weitere Tabelle anlegen. Die aktive " +
                                "Tabelle lässt sich in der Übersicht über " +
                                "„Aktueller Bestand“ wechseln.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        state.profiles.forEach { profile ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectProfile(profile.id) }
                                    .padding(vertical = 2.dp),
                            ) {
                                RadioButton(
                                    selected = profile.id == state.activeProfileId,
                                    onClick = null,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = profile.name,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (state.profiles.size > 1) {
                                    IconButton(onClick = { profileToDelete = profile }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Tabelle löschen",
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Verbindung zur Tabelle",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Jede Tabelle hat ihre eigene Apps-Script-Web-App " +
                                "mit URL und Secret. Die App schreibt direkt in das " +
                                "jeweilige Google-Sheet. Du brauchst dafür keinen " +
                                "Login in der App.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Name der Tabelle") },
                    placeholder = { Text("z. B. Werkstatt oder Lager") },
                    singleLine = true,
                )
            }

            item {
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
            }

            item {
                OutlinedTextField(
                    value = secret,
                    onValueChange = { secret = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Secret") },
                    singleLine = true,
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
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onTest(endpoint, secret) },
                        enabled = !state.testing && !state.preparing,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (state.testing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("Verbindung testen")
                    }
                    OutlinedButton(
                        onClick = { onSave(name, endpoint, secret) },
                        enabled = !state.preparing && name.isNotBlank(),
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

            state.testResult?.let { result ->
                item {
                    val isError = result.startsWith("Fehler")
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isError) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                        ),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = result,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isError) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                            )
                            OutlinedButton(onClick = onClearTest) {
                                Text("Ausblenden")
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    ),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Leere Tabelle vorbereiten",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Für ein neues, leeres Google-Sheet: legt den Titel " +
                                "und die Kopfzeile mit allen Spalten in Zeile 2 an. " +
                                "Vorhandene Daten bleiben unberührt.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { showPrepareConfirm = true },
                            enabled = !state.testing && !state.preparing &&
                                endpoint.isNotBlank() && secret.isNotBlank(),
                        ) {
                            if (state.preparing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                                Spacer(Modifier.width(8.dp))
                            } else {
                                Icon(
                                    Icons.Default.Build,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text("Tabelle vorbereiten")
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    ),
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
                            "5. Die /exec-URL oben eintragen und testen.",
                            "6. Für ein neues Sheet: „Tabelle vorbereiten“ antippen.",
                            "7. Sheet-Freigabe für Leser auf „Betrachter“ stellen.",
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

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

/** Unterseite: CSV-Import und -Export. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataSettingsScreen(
    state: UiState,
    onBack: () -> Unit,
    onImport: (List<CsvSpool>) -> Unit,
    onMessage: (String) -> Unit,
) {
    var exporting by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val importAction = rememberCsvImportAction(
        importing = state.importing,
        importDone = state.importDone,
        importTotal = state.importTotal,
        onImport = onImport,
    )

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            exporting = true
            val problem = withContext(Dispatchers.IO) {
                runCatching {
                    val output = context.contentResolver.openOutputStream(uri)
                        ?: error("Datei konnte nicht geschrieben werden.")
                    output.use { stream ->
                        stream.write(CsvExport.encode(state.spools))
                    }
                    null
                }.getOrElse { it.message ?: "Unbekannter Fehler" }
            }
            exporting = false
            onMessage(
                if (problem == null) {
                    "CSV mit ${state.spools.size} Spulen exportiert"
                } else {
                    "Export fehlgeschlagen: $problem"
                },
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Daten") },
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
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    ),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "CSV-Austausch",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "CSV-Import schreibt Spulen aus einer Datei in die Tabelle. " +
                                "Der Export speichert den aktuellen Bestand als CSV " +
                                "(Semikolon, Dezimalkomma, UTF-8 – passt direkt für Excel).",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { importAction() },
                            enabled = state.configured && !state.importing && !exporting,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                Icons.Default.UploadFile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("CSV importieren")
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { exportLauncher.launch(CsvExport.fileName()) },
                            enabled = state.spools.isNotEmpty() && !exporting && !state.importing,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (exporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    Icons.Default.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(if (exporting) "Export läuft …" else "CSV exportieren")
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Der Import ist nur für die aktive Tabelle verfügbar. " +
                        "Der Export enthält den aktuell geladenen Bestand.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

/** Unterseite: Hell/Dunkel und Startansicht. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceSettingsScreen(
    themeMode: ThemeMode,
    startView: StartView,
    onBack: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onStartViewChange: (StartView) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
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
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    ),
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
                            text = "Hell, dunkel oder automatisch nach Systemeinstellung.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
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
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    ),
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
                                FilterChip(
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

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
