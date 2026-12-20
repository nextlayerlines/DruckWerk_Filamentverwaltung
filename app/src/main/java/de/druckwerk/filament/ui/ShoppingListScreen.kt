package de.druckwerk.filament.ui

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import de.druckwerk.filament.data.Spool

/**
 * Einkaufsliste als eigene Ansicht: Die offenen Sorten stehen oben, erledigte
 * rutschen mit Häkchen nach unten. Häkchen werden je Tabelle lokal gespeichert.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingListScreen(
    spools: List<Spool>,
    lowStockPercent: Int,
    doneKeys: Set<String>,
    onBack: () -> Unit,
    onToggleDone: (String, Boolean) -> Unit,
    onClearDone: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val context = LocalContext.current
    val threshold = lowStockRatio(lowStockPercent)
    val entries = remember(spools, threshold) {
        shoppingListSpools(spools, spools, threshold)
    }
    val openEntries = entries.filterNot { it.shoppingEntryKey() in doneKeys }
    val doneEntries = entries.filter { it.shoppingEntryKey() in doneKeys }
    var confirmReset by remember { mutableStateOf(false) }

    fun shareOpen() {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Einkaufsliste Filament")
            putExtra(Intent.EXTRA_TEXT, shoppingListText(openEntries))
        }
        context.startActivity(Intent.createChooser(send, "Einkaufsliste teilen"))
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
                title = {
                    Column {
                        Text("Einkaufsliste", fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${openEntries.size} offen · ${doneEntries.size} erledigt",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { shareOpen() },
                        enabled = openEntries.isNotEmpty(),
                    ) {
                        Icon(
                            Icons.Default.IosShare,
                            contentDescription = "Offene Einträge teilen",
                        )
                    }
                    if (doneEntries.isNotEmpty()) {
                        IconButton(onClick = { confirmReset = true }) {
                            Icon(
                                Icons.Default.RestartAlt,
                                contentDescription = "Häkchen zurücksetzen",
                            )
                        }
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
                bottom = 32.dp + LocalBottomBarInset.current,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.ShoppingCart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Fast leer unter ${lowStockPercent} % – " +
                                "gleiche Sorten mit Rest werden übersprungen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (entries.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(
                                text = "Nichts nachzubestellen",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Alle Spulen haben genug Rest oder dieselbe Sorte " +
                                    "ist noch über der Fast-leer-Schwelle vorhanden.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (openEntries.isNotEmpty()) {
                item {
                    SectionLabel("Offen")
                }
                items(openEntries, key = { "open-${it.shoppingEntryKey()}" }) { spool ->
                    ShoppingEntryCard(
                        spool = spool,
                        done = false,
                        onToggle = {
                            onToggleDone(spool.shoppingEntryKey(), true)
                        },
                        onOpen = { onOpen(spool.id) },
                    )
                }
            }

            if (doneEntries.isNotEmpty()) {
                item {
                    SectionLabel("Erledigt")
                }
                items(doneEntries, key = { "done-${it.shoppingEntryKey()}" }) { spool ->
                    ShoppingEntryCard(
                        spool = spool,
                        done = true,
                        onToggle = {
                            onToggleDone(spool.shoppingEntryKey(), false)
                        },
                        onOpen = { onOpen(spool.id) },
                    )
                }
            }
        }
    }

    if (confirmReset) {
        Dialog(
            onDismissRequest = { confirmReset = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            GlassDialogSurface {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text = "Häkchen zurücksetzen?",
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Alle erledigten Einträge erscheinen wieder als offen. " +
                            "Der Bestand bleibt unverändert.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = { confirmReset = false },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Abbrechen")
                        }
                        Button(
                            onClick = {
                                onClearDone()
                                confirmReset = false
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Zurücksetzen")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp),
    )
}

@Composable
private fun ShoppingEntryCard(
    spool: Spool,
    done: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Details öffnen", onClick = onOpen),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
        tintAlpha = if (done) 0.35f else 0.55f,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = done,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary,
                    checkmarkColor = MaterialTheme.colorScheme.onPrimary,
                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = spool.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (done) TextDecoration.LineThrough else null,
                        color = if (done) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatGrams(spool.remaining),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "${spool.id} · ${shoppingListDetails(spool)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                )
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
