package de.druckwerk.filament.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.data.TableProfile
import de.druckwerk.filament.data.friendlyMessage
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

private data class GlobalSearchHit(
    val profile: TableProfile,
    val spool: Spool,
)

/**
 * Durchsucht eine oder mehrere Tabellen gleichzeitig. Die Auswahl der Tabellen
 * bleibt während der Sitzung erhalten; ein Tipp auf einen Treffer öffnet die
 * Spulendetails. Tabellen werden erst beim Auswählen geladen.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GlobalSearchScreen(
    profiles: List<TableProfile>,
    activeProfileId: String?,
    onBack: () -> Unit,
    loadSpools: suspend (String) -> List<Spool>,
    onOpen: (profileId: String, spoolId: String) -> Unit,
) {
    val readyProfiles = remember(profiles) { profiles.filter { it.ready } }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedIds by rememberSaveable {
        mutableStateOf(
            ArrayList(
                listOfNotNull(activeProfileId).filter { id ->
                    readyProfiles.any { it.id == id }
                },
            ),
        )
    }
    var refreshTick by remember { mutableIntStateOf(0) }
    var spoolsByProfile by remember { mutableStateOf<Map<String, List<Spool>>>(emptyMap()) }
    var errorsByProfile by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var loadingIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val selectedKey = remember(selectedIds) { selectedIds.toList().sorted() }

    LaunchedEffect(selectedKey, refreshTick) {
        val ids = selectedKey.filter { id -> readyProfiles.any { it.id == id } }
        if (ids.isEmpty()) {
            spoolsByProfile = emptyMap()
            errorsByProfile = emptyMap()
            loadingIds = emptySet()
            return@LaunchedEffect
        }
        loadingIds = ids.toSet()
        val loaded = coroutineScope {
            ids.map { id ->
                async { id to runCatching { loadSpools(id) } }
            }.awaitAll()
        }
        spoolsByProfile = loaded
            .mapNotNull { (id, result) -> result.getOrNull()?.let { id to it } }
            .toMap()
        errorsByProfile = loaded
            .mapNotNull { (id, result) ->
                result.exceptionOrNull()?.let { id to it.friendlyMessage() }
            }
            .toMap()
        loadingIds = emptySet()
    }

    val selectedProfiles = remember(selectedKey, readyProfiles) {
        selectedKey.mapNotNull { id -> readyProfiles.firstOrNull { it.id == id } }
    }
    val hits = remember(query, selectedProfiles, spoolsByProfile) {
        if (query.isBlank()) {
            emptyList()
        } else {
            selectedProfiles.flatMap { profile ->
                spoolsByProfile[profile.id].orEmpty()
                    .filter { it.matchesQuery(query) }
                    .map { GlobalSearchHit(profile, it) }
            }
        }
    }
    val tableErrors = errorsByProfile.filterKeys { it in selectedKey }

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
                        Text("Globale Suche", fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "Mehrere Tabellen durchsuchen",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Zurück",
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { refreshTick++ },
                        enabled = selectedKey.isNotEmpty() && loadingIds.isEmpty(),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Tabellen neu laden")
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Material, Farbe, ID, Hersteller, Ort …") },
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
                        focusedContainerColor = MaterialTheme.colorScheme.surface
                            .copy(alpha = 0.55f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                            .copy(alpha = 0.45f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary
                            .copy(alpha = 0.70f),
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            .copy(alpha = 0.35f),
                    ),
                    shape = RoundedCornerShape(18.dp),
                )
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Tabellen",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                            if (readyProfiles.size > 1) {
                                TextButton(
                                    onClick = {
                                        selectedIds = ArrayList(readyProfiles.map { it.id })
                                    },
                                ) {
                                    Text("Alle")
                                }
                                TextButton(
                                    onClick = { selectedIds = ArrayList() },
                                ) {
                                    Text("Keine")
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Eine oder mehrere Tabellen auswählen. " +
                                "Ausgewählte Tabellen werden gleichzeitig durchsucht.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        if (readyProfiles.isEmpty()) {
                            Text(
                                text = "Keine Tabelle ist bereit. Richte zuerst eine Tabelle " +
                                    "unter Einstellungen → Tabellen ein.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                readyProfiles.forEach { profile ->
                                    val selected = profile.id in selectedIds
                                    GlassFilterChip(
                                        selected = selected,
                                        onClick = {
                                            val next = ArrayList(selectedIds)
                                            if (!next.remove(profile.id)) {
                                                next.add(profile.id)
                                            }
                                            selectedIds = next
                                        },
                                        label = { Text(profile.name) },
                                        leadingIcon = if (selected) {
                                            {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (loadingIds.isNotEmpty()) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            }

            if (tableErrors.isNotEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Text(
                                text = "Nicht alle Tabellen konnten geladen werden",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Spacer(Modifier.height(6.dp))
                            tableErrors.forEach { (id, message) ->
                                val name = readyProfiles.firstOrNull { it.id == id }?.name
                                    ?: "Tabelle"
                                Text(
                                    text = "$name: $message",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item {
                val status = when {
                    selectedProfiles.isEmpty() ->
                        "Wähle mindestens eine Tabelle aus."
                    query.isBlank() ->
                        "Suchbegriff eingeben. Gesucht wird in ${selectedProfiles.size} " +
                            (if (selectedProfiles.size == 1) "Tabelle." else "Tabellen.")
                    hits.isEmpty() && loadingIds.isEmpty() ->
                        "Keine Treffer in den ausgewählten Tabellen."
                    else -> "${hits.size} " +
                        (if (hits.size == 1) "Treffer" else "Treffer") +
                        " in ${selectedProfiles.size} " +
                        (if (selectedProfiles.size == 1) "Tabelle" else "Tabellen")
                }
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }

            if (query.isNotBlank() && loadingIds.isNotEmpty() && hits.isEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Tabellen werden durchsucht …",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            items(hits, key = { "${it.profile.id}:${it.spool.id.lowercase()}" }) { hit ->
                GlobalSearchResultCard(
                    hit = hit,
                    onOpen = { onOpen(hit.profile.id, hit.spool.id) },
                )
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun GlobalSearchResultCard(
    hit: GlobalSearchHit,
    onOpen: () -> Unit,
) {
    val spool = hit.spool
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (spool.locked) {
                    Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.error,
                        shape = shape,
                    )
                } else {
                    Modifier
                },
            ),
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "Details öffnen", onClick = onOpen),
            shape = shape,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorSwatch(spool.colorHex, size = 38.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = spool.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = formatGrams(spool.remaining),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (spool.locked) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = "Gesperrt",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            text = "${spool.id} · ${spool.locationLine()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = hit.profile.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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
}
