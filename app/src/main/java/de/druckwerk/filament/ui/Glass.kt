package de.druckwerk.filament.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        leadingIcon = leadingIcon,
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

/**
 * Umschalter im Glas-Stil: eine Pille mit zwei gleich breiten Segmenten.
 * Die Auswahl wandert weich mit, ohne Schlagschatten – nur Farbe und Kante.
 */
@Composable
fun GlassSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pill = RoundedCornerShape(percent = 50)
    Row(
        modifier = modifier
            .clip(pill)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.45f))
            .border(width = 1.dp, brush = glassBorderBrush(0.7f), shape = pill)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, label ->
            val isSelected = index == selectedIndex
            val container by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                } else {
                    Color.Transparent
                },
                label = "segmentContainer",
            )
            val content by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                label = "segmentContent",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(pill)
                    .background(container)
                    .border(
                        width = 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                        } else {
                            Color.Transparent
                        },
                        shape = pill,
                    )
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(index) },
                    )
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = content,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                )
            }
        }
    }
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
    // Beschriftungen in Dialogen etwas kleiner halten, damit sie auch auf
    // schmalen Displays vollständig in die Schaltflächen passen. Buttons
    // verwenden labelLarge; alle übrigen Textstile bleiben unverändert.
    val typography = MaterialTheme.typography
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        typography = typography.copy(
            labelLarge = typography.labelLarge.copy(fontSize = 13.sp, lineHeight = 16.sp),
        ),
        shapes = MaterialTheme.shapes,
    ) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, glassBorderBrush()),
        ) {
            Column(content = content)
        }
    }
}
