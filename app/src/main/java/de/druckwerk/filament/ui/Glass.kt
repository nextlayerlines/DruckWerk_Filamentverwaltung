package de.druckwerk.filament.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.mandatorySystemGestures
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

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
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    leadingIcon: (@Composable () -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    }
    if (onLongClick == null) {
        FilterChip(
            selected = selected,
            onClick = onClick,
            label = label,
            leadingIcon = leadingIcon,
            colors = FilterChipDefaults.filterChipColors(
                containerColor = containerColor,
                labelColor = contentColor,
                selectedContainerColor = containerColor,
                selectedLabelColor = contentColor,
            ),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = selected,
                borderColor = borderColor,
                selectedBorderColor = borderColor,
            ),
        )
        return
    }

    // Material-Chips kennen kein langes Drücken. Für die Mehrfachauswahl
    // zeichnen wir den Chip deshalb selbst und nutzen combinedClickable.
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(shape)
            .combinedClickable(
                role = Role.Checkbox,
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            )
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.height(32.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                leadingIcon?.invoke()
                ProvideTextStyle(MaterialTheme.typography.labelLarge, content = label)
            }
        }
    }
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

/** Abstände der Systemleisten, die auch in Dialogen zur Verfügung stehen. */
data class DialogSystemInsets(val top: Dp = 0.dp, val bottom: Dp = 0.dp)

val LocalDialogSystemInsets = staticCompositionLocalOf { DialogSystemInsets() }

/**
 * Liest die Systemleisten-Abstände im Activity-Fenster und stellt sie den
 * Dialogen bereit. Compose-Dialoge erhalten die Insets nicht zuverlässig,
 * deshalb werden sie hier einmal zentral ermittelt.
 */
@Composable
fun ProvideDialogSystemInsets(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val bars = WindowInsets.systemBars
    val gestures = WindowInsets.mandatorySystemGestures
    val value = DialogSystemInsets(
        top = with(density) { bars.getTop(this).toDp() },
        // Die Gestenzone ist auf manchen Geräten höher als die Navigationsleiste.
        bottom = with(density) {
            maxOf(bars.getBottom(this), gestures.getBottom(this)).toDp()
        },
    )
    CompositionLocalProvider(LocalDialogSystemInsets provides value, content = content)
}

/**
 * Fenster für Glas-Dialoge: nutzt die volle Bildschirmbreite und hält nur
 * einen schmalen Rand frei. So bleiben Dialoge auch auf kleinen Displays
 * großzügig, ohne an den Rändern abgeschnitten zu werden.
 */
@Composable
fun GlassDialogWindow(
    onDismissRequest: () -> Unit,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 16.dp),
            contentAlignment = contentAlignment,
            content = content,
        )
    }
}

/** Glas-Dialog mit passender Breite; auf Tablets bleibt er bei [maxWidth]. */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 480.dp,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassDialogWindow(onDismissRequest = onDismissRequest) {
        GlassDialogSurface(
            modifier = modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth(),
            shape = shape,
            content = content,
        )
    }
}

/** Gemeinsame Glasfläche für Dialoge (halbtransparent mit Lichtkante). */
@Composable
fun GlassDialogSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    horizontalMargin: Dp = 8.dp,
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
            modifier = modifier
                .padding(horizontal = horizontalMargin)
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, glassBorderBrush()),
        ) {
            Column(content = content)
        }
    }
}

/**
 * Aktionszeile für Dialoge. Auf schmalen Displays stehen die Schaltflächen
 * untereinander, damit lange Beschriftungen wie „Weiter bearbeiten“ nicht
 * umbrechen. Die Innenabstände sind bewusst kleiner als bei Standardbuttons.
 */
@Composable
fun DialogActions(
    dismissText: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    confirmEnabled: Boolean = true,
    destructive: Boolean = false,
) {
    val padding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val stack = maxWidth < 320.dp
        val dismissButton: @Composable (Modifier) -> Unit = { buttonModifier ->
            OutlinedButton(
                onClick = onDismiss,
                modifier = buttonModifier,
                contentPadding = padding,
            ) {
                Text(dismissText)
            }
        }
        val confirmButton: @Composable (Modifier) -> Unit = { buttonModifier ->
            Button(
                onClick = onConfirm,
                modifier = buttonModifier,
                enabled = confirmEnabled,
                contentPadding = padding,
                colors = if (destructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Text(confirmText)
            }
        }

        if (stack) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                dismissButton(Modifier.fillMaxWidth())
                confirmButton(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                dismissButton(Modifier.weight(1f))
                confirmButton(Modifier.weight(1f))
            }
        }
    }
}
