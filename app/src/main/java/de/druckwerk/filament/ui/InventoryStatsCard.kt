package de.druckwerk.filament.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Zusammenfassung des Bestands: Anzahl, Gesamtrest, fast leere Spulen und
 * Refills. Aufgeklappt zeigt sie die Verteilung nach Material.
 */
@Composable
internal fun InventoryStatsCard(
    stats: InventoryStats,
    expanded: Boolean,
    onToggle: () -> Unit,
    selectedMaterials: List<String> = emptyList(),
    onMaterialClick: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(0.dp),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        onClickLabel = if (expanded) {
                            "Statistik einklappen"
                        } else {
                            "Statistik ausklappen"
                        },
                        onClick = onToggle,
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.BarChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Statistik",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = buildString {
                            append("${stats.totalSpools} Spulen · ")
                            append(formatGramsShort(stats.totalRemaining))
                            if (stats.pricedSpools > 0) {
                                append(" · ")
                                append(formatEuroShort(stats.totalValue))
                            }
                            append(" · ${stats.lowStock} fast leer")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) {
                        Icons.Default.ExpandLess
                    } else {
                        Icons.Default.ExpandMore
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile(
                            label = "Spulen",
                            value = stats.totalSpools.toString(),
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            label = "Rest",
                            value = formatGramsShort(stats.totalRemaining),
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            label = "Lagerwert",
                            value = formatEuroShort(stats.totalValue),
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            label = "Restwert",
                            value = formatEuroShort(stats.remainingValue),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile(
                            label = "Fast leer",
                            value = stats.lowStock.toString(),
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            label = "Refill",
                            value = stats.refill.toString(),
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            label = "Ø €/kg",
                            value = stats.pricePerKg?.let { formatEuro(it) } ?: "–",
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            label = "Im Drucker",
                            value = stats.inPrinter.toString(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (stats.pricedSpools < stats.totalSpools) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Preise erfasst für ${stats.pricedSpools} von " +
                                "${stats.totalSpools} Spulen.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (stats.materials.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Verteilung nach Material · antippen zum Filtern",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        val maxRemaining = stats.materials.maxOf { it.remaining }
                        stats.materials.forEach { material ->
                            MaterialBar(
                                stat = material,
                                maxRemaining = maxRemaining,
                                selected = selectedMaterials.any {
                                    it.equals(material.material, ignoreCase = true)
                                },
                                onClick = { onMaterialClick(material.material) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.45f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                shape = shape,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MaterialBar(
    stat: MaterialStat,
    maxRemaining: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val fraction = if (maxRemaining > 0) {
        (stat.remaining.toFloat() / maxRemaining).coerceIn(0f, 1f)
    } else {
        0f
    }
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                } else {
                    Color.Transparent
                },
            )
            .clickable(
                onClickLabel = if (selected) {
                    "Materialfilter ${stat.material} entfernen"
                } else {
                    "Nach ${stat.material} filtern"
                },
                onClick = onClick,
            )
            .padding(horizontal = 6.dp, vertical = 5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stat.material,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = buildString {
                    append("${stat.count} · ${formatGramsShort(stat.remaining)}")
                    if (stat.remainingValue > 0) {
                        append(" · ")
                        append(formatEuroShort(stat.remainingValue))
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(
                            alpha = if (selected) 0.95f else 0.72f,
                        ),
                    ),
            )
        }
    }
}
