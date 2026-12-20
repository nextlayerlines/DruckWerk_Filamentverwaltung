package de.druckwerk.filament.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import de.druckwerk.filament.data.BottomBarAction

/** Seiten, auf denen die untere Schnellzugriffsleiste erscheint. */
private val bottomBarRoutes = setOf(
    "inventory",
    "shopping",
    "watchlist",
    "search",
    "settings/inventory",
    "settings/data-quality",
    "settings/printers",
)

internal fun showBottomBarOnRoute(route: String?): Boolean = route in bottomBarRoutes

/** Markiert den Menüpunkt, der zur aktuellen Seite gehört. */
internal fun bottomBarActionForRoute(route: String?): BottomBarAction? = when (route) {
    "inventory" -> BottomBarAction.HOME
    "shopping" -> BottomBarAction.SHOPPING_LIST
    "watchlist" -> BottomBarAction.WATCHLIST
    "search" -> BottomBarAction.GLOBAL_SEARCH
    "settings" -> BottomBarAction.SETTINGS
    "settings/inventory" -> BottomBarAction.INVENTORY
    "settings/data-quality" -> BottomBarAction.DATA_QUALITY
    "settings/printers" -> BottomBarAction.PRINTERS
    else -> null
}

internal fun BottomBarAction.label(): String = when (this) {
    BottomBarAction.HOME -> "Bestand"
    BottomBarAction.SHOPPING_LIST -> "Einkaufsliste"
    BottomBarAction.WATCHLIST -> "Merkzettel"
    BottomBarAction.GLOBAL_SEARCH -> "Globale Suche"
    BottomBarAction.INVENTORY -> "Inventur"
    BottomBarAction.DATA_QUALITY -> "Daten prüfen"
    BottomBarAction.PRINTERS -> "Was ist eingelegt?"
    BottomBarAction.SETTINGS -> "Einstellungen"
    BottomBarAction.REFRESH -> "Aktualisieren"
}

internal fun BottomBarAction.icon(): ImageVector = when (this) {
    BottomBarAction.HOME -> Icons.Default.Home
    BottomBarAction.SHOPPING_LIST -> Icons.Default.ShoppingCart
    BottomBarAction.WATCHLIST -> Icons.Default.Bookmark
    BottomBarAction.GLOBAL_SEARCH -> Icons.Default.Search
    BottomBarAction.INVENTORY -> Icons.Default.Inventory2
    BottomBarAction.DATA_QUALITY -> Icons.Default.CheckCircle
    BottomBarAction.PRINTERS -> Icons.Default.Print
    BottomBarAction.SETTINGS -> Icons.Default.Settings
    BottomBarAction.REFRESH -> Icons.Default.Refresh
}

/**
 * Höhe der unteren Leiste samt Navigationsbereich. Scrollbare Seiten halten
 * diesen Betrag am Ende frei, während der Inhalt bis unter das Glas reicht.
 */
internal val LocalBottomBarInset = staticCompositionLocalOf { 0.dp }

/**
 * Schwebende Glasleiste am unteren Rand. In der Mitte sitzt immer die
 * Scan-Taste; links und rechts davon stehen je zwei frei belegbare Plätze.
 */
@Composable
internal fun AppBottomBar(
    slots: List<BottomBarAction?>,
    activeAction: BottomBarAction?,
    onAction: (BottomBarAction) -> Unit,
    onScan: () -> Unit,
    showItems: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    // Schmale Glasleiste (56 dp); die Scan-Taste (68 dp) ragt oben und unten
    // darüber hinaus. Die fünf Elemente sitzen gleichmäßig über die Breite.
    val barShape = RoundedCornerShape(percent = 50)
    val barTint = lerp(colors.primaryContainer, colors.primary, 0.20f)
    val scanTint = lerp(colors.surface, colors.primaryContainer, 0.8f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            // Tippen auf die Leiste (auch zwischen den Menüpunkten oder auf
            // leere Plätze) darf nicht zum Inhalt dahinter durchgehen.
            .pointerInput(Unit) { detectTapGestures { } }
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 10.dp),
    ) {
        if (showItems) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .height(56.dp)
                    .liquidGlass(
                        shape = barShape,
                        tint = barTint,
                        tintAlpha = if (dark) 0.82f else 0.66f,
                        glowColor = colors.primary,
                    ),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(horizontal = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showItems) {
                BottomBarSlot(slots.getOrNull(0), activeAction, onAction, Modifier.weight(1f))
                BottomBarSlot(slots.getOrNull(1), activeAction, onAction, Modifier.weight(1f))
            } else {
                Box(Modifier.weight(1f))
                Box(Modifier.weight(1f))
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(68.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .liquidGlass(
                            shape = CircleShape,
                            tint = scanTint,
                            tintAlpha = if (dark) 0.88f else 0.80f,
                            glowColor = colors.primary,
                            strong = true,
                            opaque = true,
                        )
                        .clickable(role = Role.Button, onClick = onScan),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterCenterFocus,
                        contentDescription = "Scannen",
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
            if (showItems) {
                BottomBarSlot(slots.getOrNull(2), activeAction, onAction, Modifier.weight(1f))
                BottomBarSlot(slots.getOrNull(3), activeAction, onAction, Modifier.weight(1f))
            } else {
                Box(Modifier.weight(1f))
                Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BottomBarSlot(
    action: BottomBarAction?,
    activeAction: BottomBarAction?,
    onAction: (BottomBarAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.height(68.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (action == null) return@Box
        val active = action == activeAction
        val primary = MaterialTheme.colorScheme.primary
        val contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        Box(
            modifier = Modifier
                .size(46.dp)
                .then(
                    if (active) {
                        Modifier.liquidGlass(
                            shape = CircleShape,
                            tint = primary,
                            tintAlpha = 0.10f,
                            glowColor = primary,
                        )
                    } else {
                        Modifier.clip(CircleShape)
                    },
                )
                .clickable(role = Role.Button) { onAction(action) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = action.icon(),
                contentDescription = action.label(),
                tint = if (active) primary else contentColor.copy(alpha = 0.9f),
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

/**
 * „Liquid Glass“ für die untere Leiste: halbtransparente Tönung mit weichem
 * Lichtverlauf, Glanzsaum oben und leuchtender Lichtkante rundum. Die
 * Lichtkanten liegen bewusst ohne Schlagschatten direkt auf der Fläche.
 */
@Composable
private fun Modifier.liquidGlass(
    shape: Shape,
    tint: Color,
    tintAlpha: Float,
    glowColor: Color,
    strong: Boolean = false,
    opaque: Boolean = false,
): Modifier {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return this
        .clip(shape)
        .drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            val path = Path().apply { addOutline(outline) }
            val topAlpha = if (opaque) 1f else (tintAlpha + 0.10f).coerceAtMost(0.96f)
            val baseAlpha = if (opaque) 1f else tintAlpha
            val bottomAlpha = if (opaque) 1f else (tintAlpha + 0.04f).coerceAtMost(0.96f)
            val base = Brush.verticalGradient(
                0f to tint.copy(alpha = topAlpha),
                0.42f to tint.copy(alpha = baseAlpha),
                1f to tint.copy(alpha = bottomAlpha),
                startY = 0f,
                endY = size.height,
            )
            // Weicher Lichtschein von oben und ein dezenter Schimmer unten.
            val sheen = Brush.verticalGradient(
                0f to Color.White.copy(alpha = if (dark) 0.10f else 0.30f),
                0.30f to Color.White.copy(alpha = if (dark) 0.03f else 0.06f),
                0.55f to Color.Transparent,
                1f to Color.White.copy(alpha = if (dark) 0.03f else 0.05f),
                startY = 0f,
                endY = size.height,
            )
            // Leuchtender Farbschein hinter der Mitte, wie im Glasmockup.
            val glow = Brush.radialGradient(
                colors = listOf(
                    glowColor.copy(alpha = if (dark) 0.16f else 0.12f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.5f, size.height * 0.08f),
                radius = size.width.coerceAtLeast(size.height) * 0.58f,
            )
            val bottomGlow = Brush.radialGradient(
                colors = listOf(
                    glowColor.copy(alpha = if (dark) 0.10f else 0.06f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.5f, size.height * 0.96f),
                radius = size.width * 0.55f,
            )
            // Breiter Innen-Lichtsaum plus scharfe helle Glaskante.
            val innerRim = Brush.verticalGradient(
                0f to Color.White.copy(alpha = if (dark) 0.26f else 0.60f),
                0.32f to Color.White.copy(alpha = 0.06f),
                0.72f to Color.White.copy(alpha = 0.04f),
                1f to Color.White.copy(alpha = if (dark) 0.16f else 0.36f),
                startY = 0f,
                endY = size.height,
            )
            val sharpRim = Brush.verticalGradient(
                0f to Color.White.copy(alpha = if (dark) 0.68f else 0.90f),
                0.38f to Color.White.copy(alpha = if (dark) 0.12f else 0.36f),
                0.68f to Color.White.copy(alpha = if (dark) 0.08f else 0.22f),
                0.86f to glowColor.copy(alpha = if (dark) 0.36f else 0.28f),
                1f to Color.White.copy(alpha = if (dark) 0.42f else 0.60f),
                startY = 0f,
                endY = size.height,
            )
            onDrawBehind {
                drawPath(path, base)
                drawPath(path, glow)
                drawPath(path, bottomGlow)
                drawPath(path, sheen)
                drawPath(
                    path,
                    innerRim,
                    style = Stroke(width = (if (strong) 4.dp else 3.dp).toPx()),
                )
                drawPath(
                    path,
                    sharpRim,
                    style = Stroke(width = 1.2.dp.toPx()),
                )
            }
        }
}
