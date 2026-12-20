package de.druckwerk.filament.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import de.druckwerk.filament.data.Spool

/**
 * Prüft den aktiven Bestand auf fehlende oder unplausible Angaben. Die Liste
 * lässt sich nach Hinweisart filtern; ein Tipp öffnet die betroffene Spule.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataQualityScreen(
    spools: List<Spool>,
    hiddenIssues: Set<String> = emptySet(),
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    onIssueEnabledChange: (DataIssueType, Boolean) -> Unit = { _, _ -> },
) {
    val rows = remember(spools, hiddenIssues) { dataIssues(spools, hiddenIssues) }
    val counts = remember(rows) { dataIssueCounts(rows) }
    val hints = remember(rows) { rows.sumOf { it.issues.size } }
    var filter by remember { mutableStateOf<DataIssueType?>(null) }
    var showIssueSettings by remember { mutableStateOf(false) }
    val visible = remember(rows, filter) {
        filter?.let { type -> rows.filter { type in it.issues } } ?: rows
    }
    val allHidden = DataIssueType.entries.all { it.name in hiddenIssues }

    if (showIssueSettings) {
        DataIssueSettingsDialog(
            hiddenIssues = hiddenIssues,
            onIssueEnabledChange = onIssueEnabledChange,
            onDismiss = { showIssueSettings = false },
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
                title = { Text("Daten prüfen") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
                actions = {
                    IconButton(onClick = { showIssueSettings = true }) {
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = "Meldungen auswählen",
                        )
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (rows.isEmpty()) {
                                Icons.Default.CheckCircle
                            } else {
                                Icons.Default.Warning
                            },
                            contentDescription = null,
                            tint = if (rows.isEmpty()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                            modifier = Modifier.size(30.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (rows.isEmpty()) {
                                    if (allHidden) "Keine Meldungen aktiv" else "Alles in Ordnung"
                                } else {
                                    val spoolsLabel = if (rows.size == 1) "Spule" else "Spulen"
                                    "${rows.size} $spoolsLabel mit Hinweisen"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = if (rows.isEmpty()) {
                                    if (allHidden) {
                                        "Alle Meldungsarten sind ausgeblendet. Über das " +
                                            "Symbol oben lassen sie sich wieder einschalten."
                                    } else {
                                        "Keine fehlenden oder unplausiblen Angaben gefunden."
                                    }
                                } else {
                                    val hintsLabel = if (hints == 1) "Hinweis" else "Hinweise"
                                    "$hints $hintsLabel. Tippe auf eine Spule, um sie zu öffnen."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (rows.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            GlassFilterChip(
                                selected = filter == null,
                                onClick = { filter = null },
                                label = { Text("Alle (${rows.size})") },
                            )
                        }
                        items(DataIssueType.entries.filter { counts[it] != null }) { type ->
                            GlassFilterChip(
                                selected = filter == type,
                                onClick = { filter = if (filter == type) null else type },
                                label = { Text("${type.label} (${counts[type]})") },
                            )
                        }
                    }
                }

                if (visible.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Keine Spule mit diesem Hinweis.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    items(visible, key = { it.spool.id }) { row ->
                        DataQualityCard(row = row, onOpen = onOpen)
                    }
                }
            }
        }
    }
}

@Composable
private fun DataIssueSettingsDialog(
    hiddenIssues: Set<String>,
    onIssueEnabledChange: (DataIssueType, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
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
                    text = "Meldungen auswählen",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Nur eingeschaltete Meldungen erscheinen in der Datenprüfung. " +
                        "Ausgeschaltete Angaben werden weiterhin geprüft, aber nicht angezeigt.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                DataIssueType.entries.forEach { type ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = type.label,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Switch(
                            checked = type.name !in hiddenIssues,
                            onCheckedChange = { enabled ->
                                onIssueEnabledChange(type, enabled)
                            },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Fertig")
                }
            }
        }
    }
}

@Composable
private fun DataQualityCard(row: SpoolIssues, onOpen: (String) -> Unit) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen(row.spool.id) },
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            ColorSwatch(row.spool.colorHex)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.spool.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOf(row.spool.id, row.spool.manufacturer)
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                row.issues.forEach { issue ->
                    Text(
                        text = "• ${issue.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
