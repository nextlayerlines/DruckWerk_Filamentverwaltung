package de.druckwerk.filament.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.druckwerk.filament.data.Spool
import kotlin.math.roundToInt

/** Rückfallwert, wenn für eine Spule kein Füllgewicht hinterlegt ist. */
private const val REST_REFERENCE_GRAMS = 1000f

/** Grenzen für die Kartengröße beim Zoomen. */
internal const val MIN_CARD_COLUMNS = 2
internal const val MAX_CARD_COLUMNS = 8

/** Standardgröße, auf die ein Doppel-Tipp zurücksetzt. */
internal const val DEFAULT_CARD_COLUMNS = 5

/** Erlaubt die Kartengröße per Zwei-Finger-Zoom. */
internal fun zoomedColumnCount(baseline: Int, zoom: Float): Int {
    if (!zoom.isFinite() || zoom <= 0f) return baseline
    return (baseline / zoom).roundToInt().coerceIn(MIN_CARD_COLUMNS, MAX_CARD_COLUMNS)
}

/**
 * Farbkarten-Ansicht: nach Filamenttyp gruppiert, je Spule eine quadratische
 * Karte in der hinterlegten HEX-Farbe. Tippen öffnet die Spulendetails.
 */
@Composable
fun ColorBoard(
    spools: List<Spool>,
    onOpen: (String) -> Unit,
    onWeigh: (String) -> Unit = {},
    canWeigh: Boolean = true,
    columns: Int = 0,
    onColumnsChange: (Int) -> Unit = {},
    resetColumns: Int = DEFAULT_CARD_COLUMNS,
    modifier: Modifier = Modifier,
) {
    val groups = remember(spools) {
        spools
            .groupBy { it.material.ifBlank { "Ohne Material" } }
            .toSortedMap(String.CASE_INSENSITIVE_ORDER)
    }
    // Doppel-Tipp irgendwo auf der Fläche setzt auf die eingestellte Größe zurück.
    val updateColumns by rememberUpdatedState(onColumnsChange)
    val resetTo by rememberUpdatedState(
        resetColumns.coerceIn(MIN_CARD_COLUMNS, MAX_CARD_COLUMNS),
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                // Karten behandeln ihren eigenen Doppel-Tipp; hier kommen
                // Überschriften, Lücken und freie Flächen an.
                detectTapGestures(onDoubleTap = { updateColumns(resetTo) })
            },
    ) {
        // Ohne Zoom 4–5 Karten nebeneinander auf dem Handy, mehr auf Tablets.
        val autoColumns = ((maxWidth + 8.dp) / 76.dp).toInt()
            .coerceIn(3, 6)
        val effectiveColumns = if (columns > 0) {
            columns.coerceIn(MIN_CARD_COLUMNS, MAX_CARD_COLUMNS)
        } else {
            autoColumns
        }
        val currentColumns by rememberUpdatedState(effectiveColumns)

        LazyVerticalGrid(
            columns = GridCells.Fixed(effectiveColumns),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                // Ohne fillMaxSize misst das Lazy-Grid nur die Höhe seines
                // Inhalts. Bei wenigen Karten läge die Zoom-Geste dann nur auf
                // den Karten und nicht auf der freien Fläche darunter.
                .fillMaxSize()
                .pointerInput(Unit) {
                    // Nur Zwei-Finger-Gesten auswerten; Ein-Finger-Wischen
                    // bleibt dem Scrollen der Liste überlassen.
                    awaitEachGesture {
                        var baseline = currentColumns
                        var accumulatedZoom = 1f

                        do {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.count { it.pressed }
                            if (pressed >= 2) {
                                val zoomChange = event.calculateZoom()
                                if (zoomChange.isFinite() && zoomChange > 0f) {
                                    accumulatedZoom *= zoomChange
                                    val target = zoomedColumnCount(baseline, accumulatedZoom)
                                    if (target != baseline) {
                                        updateColumns(target)
                                        baseline = target
                                        accumulatedZoom = 1f
                                    }
                                }
                                // Verhindert, dass die Liste während des Zoomens scrollt.
                                event.changes.forEach { if (it.pressed) it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                },
        ) {
            groups.forEach { (material, groupSpools) ->
                item(key = "header-$material", span = { GridItemSpan(maxLineSpan) }) {
                    ColorGroupHeader(material = material, spools = groupSpools)
                }
                items(
                    items = groupSpools.sortedWith(
                        compareBy(
                            { colorHueOrder(it.colorHex) },
                            { it.color.lowercase() },
                            { it.id },
                        ),
                    ),
                    key = { it.id },
                ) { spool ->
                    ColorCard(
                        spool = spool,
                        onClick = { onOpen(spool.id) },
                        onDoubleClick = { onColumnsChange(resetTo) },
                        onLongClick = if (canWeigh) {
                            { onWeigh(spool.id) }
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorGroupHeader(material: String, spools: List<Spool>) {
    val grams = spools.sumOf { it.remaining ?: 0 }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = material,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "${spools.size} ${if (spools.size == 1) "Spule" else "Spulen"} · " +
                formatGrams(grams),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ColorCard(
    spool: Spool,
    onClick: () -> Unit,
    onDoubleClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val color = parseHexColor(spool.colorHex)
    val shape = RoundedCornerShape(14.dp)
    val description = listOf(
        spool.material,
        spool.color,
        spool.id,
        spool.remaining?.let { "$it g Rest" },
    )
        .filterNotNull()
        .filter { it.isNotBlank() }
        .joinToString(", ")

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(color ?: MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                shape = shape,
            )
            .combinedClickable(
                onClickLabel = "Details öffnen",
                onLongClickLabel = if (onLongClick != null) "Gewicht erfassen" else null,
                onDoubleClick = onDoubleClick,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (color == null) {
            Icon(
                imageVector = Icons.Default.Palette,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }

        spool.remaining?.let { remaining ->
            val reference = spool.fillWeight?.takeIf { it > 0 }?.toFloat()
                ?: REST_REFERENCE_GRAMS
            RestBar(
                fraction = (remaining / reference).coerceIn(0f, 1f),
                darkOverlay = (color ?: MaterialTheme.colorScheme.surfaceVariant).luminance() > 0.5f,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            )
        }
    }
}

/** Dezenter Füllstandsbalken unten auf der Farbkarte. */
@Composable
private fun RestBar(fraction: Float, darkOverlay: Boolean, modifier: Modifier = Modifier) {
    val track = if (darkOverlay) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.22f)
    val fill = if (darkOverlay) Color.Black.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.85f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(track),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(fill),
        )
    }
}
