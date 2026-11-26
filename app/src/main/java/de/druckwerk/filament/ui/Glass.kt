package de.druckwerk.filament.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/**
 * Prototyp „Liquid Glass“: weicher Farbverlauf mit zwei Lichtinseln hinter
 * der Übersicht. Erst dadurch wirken die halbtransparenten Flächen wie Glas.
 */
@Composable
fun Modifier.glassBackdrop(): Modifier {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    val primaryGlow = colors.primary.copy(alpha = if (dark) 0.20f else 0.13f)
    val tertiaryGlow = colors.tertiary.copy(alpha = if (dark) 0.16f else 0.10f)
    val base = listOf(
        colors.background,
        colors.surfaceContainerLow,
        colors.background,
    )

    return drawBehind {
        drawRect(
            Brush.linearGradient(
                colors = base,
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            ),
        )
        val primaryCenter = Offset(size.width * 0.15f, size.height * 0.10f)
        val primaryRadius = size.minDimension * 0.95f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryGlow, Color.Transparent),
                center = primaryCenter,
                radius = primaryRadius,
            ),
            radius = primaryRadius,
            center = primaryCenter,
        )
        val tertiaryCenter = Offset(size.width * 0.95f, size.height * 0.62f)
        val tertiaryRadius = size.minDimension * 0.85f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tertiaryGlow, Color.Transparent),
                center = tertiaryCenter,
                radius = tertiaryRadius,
            ),
            radius = tertiaryRadius,
            center = tertiaryCenter,
        )
    }
}

/** Lichtkante eines Glaselements: oben hell, zur Mitte transparent, unten dezent. */
@Composable
fun glassBorderBrush(strength: Float = 1f): Brush {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val top = (if (dark) 0.26f else 0.85f) * strength
    val middle = (if (dark) 0.05f else 0.12f) * strength
    return Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = top),
            Color.White.copy(alpha = middle),
            Color.White.copy(alpha = top * 0.55f),
        ),
    )
}

/**
 * Halbtransparente Fläche mit Lichtkante – der Grundbaustein der Glas-Optik.
 * Bewusst ohne Schlagschatten: Die Tiefe entsteht nur über die helle Kante
 * und die Transluzenz, in beiden Modi.
 */
@Composable
fun Modifier.glassSurface(
    shape: Shape = RoundedCornerShape(22.dp),
    tint: Color = MaterialTheme.colorScheme.surface,
    tintAlpha: Float = 0.55f,
): Modifier {
    val topAlpha = (tintAlpha + 0.12f).coerceAtMost(0.95f)
    return this
        .clip(shape)
        .background(
            Brush.linearGradient(
                colors = listOf(
                    tint.copy(alpha = topAlpha),
                    tint.copy(alpha = tintAlpha),
                ),
            ),
        )
        .border(width = 1.dp, brush = glassBorderBrush(), shape = shape)
}

/** Filter-Chip im Glas-Stil, passend zu Suche und Karten. */
@Composable
fun GlassFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
            selectedLabelColor = MaterialTheme.colorScheme.primary,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
        ),
    )
}

/** Glas-Karte mit passender Textfarbe für beliebige Inhalte. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    tintAlpha: Float = 0.55f,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = modifier
                .glassSurface(shape = shape, tintAlpha = tintAlpha)
                .padding(contentPadding),
            content = content,
        )
    }
}

/** Glasfläche für Kamera-Screens: dunkel getönt, damit weiße Schrift lesbar bleibt. */
@Composable
fun Modifier.cameraGlassSurface(shape: Shape = RoundedCornerShape(22.dp)): Modifier =
    glassSurface(shape = shape, tint = Color(0xFF0B0F19), tintAlpha = 0.62f)

/** Gemeinsame Glasfläche für Dialoge (halbtransparent mit Lichtkante). */
@Composable
fun GlassDialogSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, glassBorderBrush()),
    ) {
        Column(content = content)
    }
}
