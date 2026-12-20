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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.druckwerk.filament.R
import de.druckwerk.filament.data.DryingIntervals
import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.data.dryingDue
import java.time.LocalDate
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
 * Farbkarten-Ansicht: nach Filamenttyp gruppiert, je Spulengruppe eine
 * quadratische Karte in der hinterlegten HEX-Farbe. Tippen öffnet die
 * Spulendetails; bei mehreren gleichen Spulen erscheint ein Zähler.
 */
@Composable
fun ColorBoard(
    groups: List<SpoolGroup>,
    onOpen: (String) -> Unit,
    onOpenGroup: (List<Spool>) -> Unit = {},
    onWeigh: (String) -> Unit = {},
    canWeigh: Boolean = true,
    columns: Int = 0,
    onColumnsChange: (Int) -> Unit = {},
    resetColumns: Int = DEFAULT_CARD_COLUMNS,
    today: LocalDate = LocalDate.now(),
    dryingIntervals: DryingIntervals = DryingIntervals(),
    showDrying: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val materialGroups = remember(groups) {
        groups
            .groupBy { it.lead.material.trim().ifBlank { NO_MATERIAL_LABEL } }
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
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                bottom = 96.dp + LocalBottomBarInset.current,
            ),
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
            materialGroups.forEach { (material, groupList) ->
                item(key = "header-$material", span = { GridItemSpan(maxLineSpan) }) {
                    ColorGroupHeader(material = material, groups = groupList)
                }
                items(
                    items = groupList.sortedWith(
                        compareBy(
                            { colorHueOrder(it.lead.colorHex) },
                            { it.lead.color.lowercase() },
                            { it.lead.id },
                        ),
                    ),
                    key = { it.lead.id },
                ) { group ->
                    ColorCard(
                        group = group,
                        onClick = {
                            if (group.count > 1) {
                                onOpenGroup(group.spools)
                            } else {
                                onOpen(group.lead.id)
                            }
                        },
                        onDoubleClick = { onColumnsChange(resetTo) },
                        onLongClick = if (canWeigh && group.count == 1) {
                            { onWeigh(group.lead.id) }
                        } else {
                            null
                        },
                        today = today,
                        dryingIntervals = dryingIntervals,
                        showDrying = showDrying,
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorGroupHeader(material: String, groups: List<SpoolGroup>) {
    val count = groups.sumOf { it.count }
    val grams = groups.sumOf { it.remaining ?: 0 }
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
            text = "$count ${if (count == 1) "Spule" else "Spulen"} · " +
                formatGrams(grams),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ColorCard(
    group: SpoolGroup,
    onClick: () -> Unit,
    onDoubleClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    today: LocalDate = LocalDate.now(),
    dryingIntervals: DryingIntervals = DryingIntervals(),
    showDrying: Boolean = true,
) {
    val spool = group.lead
    val colors = parseHexColors(spool.colorHex)
    val shape = RoundedCornerShape(14.dp)
    val darkOverlay = (
        colorValueLuminance(spool.colorHex)
            ?: MaterialTheme.colorScheme.surfaceVariant.luminance()
        ) > 0.5f
    val dryingDue = showDrying && group.spools.any { it.dryingDue(today, dryingIntervals) }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(shape)
            .then(
                if (colors.any { it.alpha < 1f }) {
                    Modifier.alphaCheckerboard()
                } else {
                    Modifier
                },
            )
            .then(
                if (colors.isNotEmpty()) {
                    Modifier.colorValueBackground(spool.colorHex)
                } else {
                    Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                },
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                shape = shape,
            )
            .combinedClickable(
                onClickLabel = "Details öffnen",
                onLongClickLabel = if (onLongClick != null) "Schnelländerung" else null,
                onDoubleClick = onDoubleClick,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .semantics { contentDescription = group.contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        if (colors.isEmpty()) {
            Icon(
                imageVector = Icons.Default.Palette,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }

        if (group.hasLocked || group.hasPrinter || dryingDue) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (group.hasLocked) {
                    CardBadge(
                        icon = Icons.Default.Lock,
                        darkOverlay = darkOverlay,
                        alert = true,
                    )
                }
                if (group.hasPrinter) {
                    CardBadge(
                        icon = Icons.Default.Print,
                        darkOverlay = darkOverlay,
                    )
                }
                if (dryingDue) {
                    CardBadge(
                        icon = ImageVector.vectorResource(R.drawable.ic_tumble_dryer),
                        darkOverlay = darkOverlay,
                        alert = true,
                    )
                }
            }
        }

        if (group.count > 1) {
            Text(
                text = "×${group.count}",
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (darkOverlay) {
                            Color.Black.copy(alpha = 0.42f)
                        } else {
                            Color.White.copy(alpha = 0.55f)
                        },
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (darkOverlay) Color.White else Color.Black,
            )
        }

        group.remaining?.let { remaining ->
            val reference = group.fillReference.toFloat()
                .takeIf { it > 0 }
                ?: REST_REFERENCE_GRAMS
            RestBar(
                fraction = (remaining / reference).coerceIn(0f, 1f),
                darkOverlay = darkOverlay,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            )
        }
    }
}

/** Kleines Symbol-Badge oben links auf der Farbkarte (Drucker/Trocknung). */
@Composable
private fun CardBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    darkOverlay: Boolean,
    alert: Boolean = false,
) {
    val background = when {
        alert -> Color(0xFFB3261E).copy(alpha = 0.85f)
        darkOverlay -> Color.Black.copy(alpha = 0.42f)
        else -> Color.White.copy(alpha = 0.62f)
    }
    val tint = if (alert) {
        Color.White
    } else if (darkOverlay) {
        Color.White
    } else {
        Color.Black
    }
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(12.dp),
        )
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
