package de.druckwerk.filament.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.druckwerk.filament.R
import de.druckwerk.filament.data.DryingIntervals
import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.data.dryingDue
import de.druckwerk.filament.data.dryingStatusLabel
import java.time.LocalDate

/**
 * Unterseite: Trocknungs-Erinnerung ein- oder ausschalten und die
 * Erinnerungsintervalle je Materialfamilie in Tagen festlegen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DryingSettingsScreen(
    reminder: Boolean,
    intervals: DryingIntervals,
    spools: List<Spool> = emptyList(),
    onBack: () -> Unit,
    onReminderChange: (Boolean) -> Unit,
    onDaysChange: (String, Int) -> Unit,
    onOpenSpool: (String) -> Unit = {},
) {
    val today = remember { LocalDate.now() }
    val dueSpools = remember(spools, intervals, today) {
        spools.filter { it.dryingDue(today, intervals) }
            .sortedBy { it.material.lowercase() }
    }
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
                title = { Text("Trocknung") },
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
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            ImageVector.vectorResource(R.drawable.ic_tumble_dryer),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.width(26.dp),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Trocknungs-Erinnerung",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Badge, Filter und Liste fälliger Spulen anzeigen. " +
                                    "Fällig wird eine Spule erst, wenn ein Trocknungsdatum " +
                                    "erfasst ist.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = reminder, onCheckedChange = onReminderChange)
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
                            text = "Intervalle",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Nach wie vielen Tagen eine Spule wieder getrocknet " +
                                "werden sollte.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        IntervalField(
                            label = "PLA",
                            days = intervals.pla,
                            onDaysChange = { onDaysChange("PLA", it) },
                        )
                        IntervalField(
                            label = "PETG",
                            days = intervals.petg,
                            onDaysChange = { onDaysChange("PETG", it) },
                        )
                        IntervalField(
                            label = "TPU",
                            days = intervals.tpu,
                            onDaysChange = { onDaysChange("TPU", it) },
                        )
                        IntervalField(
                            label = "ABS",
                            days = intervals.abs,
                            onDaysChange = { onDaysChange("ABS", it) },
                        )
                        IntervalField(
                            label = "ASA",
                            days = intervals.asa,
                            onDaysChange = { onDaysChange("ASA", it) },
                        )
                        IntervalField(
                            label = "PC",
                            days = intervals.pc,
                            onDaysChange = { onDaysChange("PC", it) },
                        )
                        IntervalField(
                            label = "PVA",
                            days = intervals.pva,
                            onDaysChange = { onDaysChange("PVA", it) },
                        )
                        IntervalField(
                            label = "Nylon (PA)",
                            days = intervals.pa,
                            onDaysChange = { onDaysChange("PA", it) },
                        )
                        IntervalField(
                            label = "Sonstige",
                            days = intervals.other,
                            onDaysChange = { onDaysChange("OTHER", it) },
                        )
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
                            Text(
                                text = "Fällige Spulen",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = dueSpools.size.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        if (dueSpools.isEmpty()) {
                            Text(
                                text = if (reminder) {
                                    "Aktuell ist keine Spule fällig."
                                } else {
                                    "Die Erinnerung ist ausgeschaltet."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            dueSpools.take(12).forEach { spool ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(
                                            onClickLabel = "Details öffnen",
                                        ) { onOpenSpool(spool.id) }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ColorSwatch(spool.colorHex, size = 24.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "${spool.id} · ${spool.displayName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = spool.dryingStatusLabel(today, intervals),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                            if (dueSpools.size > 12) {
                                Text(
                                    text = "… und ${dueSpools.size - 12} weitere",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
private fun IntervalField(
    label: String,
    days: Int,
    onDaysChange: (Int) -> Unit,
) {
    var text by remember(days) { mutableStateOf(days.toString()) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = text,
            onValueChange = { raw ->
                val digits = raw.filter(Char::isDigit)
                text = digits
                digits.toIntOrNull()?.let(onDaysChange)
            },
            modifier = Modifier.width(110.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            label = { Text("Tage") },
        )
    }
}
