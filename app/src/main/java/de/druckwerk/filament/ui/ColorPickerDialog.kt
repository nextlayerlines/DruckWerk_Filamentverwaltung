package de.druckwerk.filament.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private val filamentPresets = listOf(
    "Schwarz" to "#111111",
    "Weiß" to "#FFFFFF",
    "Grau" to "#808080",
    "Silber" to "#C0C0C0",
    "Rot" to "#D32F2F",
    "Orange" to "#F57C00",
    "Gelb" to "#F8DE00",
    "Grün" to "#388E3C",
    "Apfelgrün" to "#8BC34A",
    "Türkis" to "#00897B",
    "Blau" to "#1976D2",
    "Hellblau" to "#4FC3F7",
    "Navy" to "#1A237E",
    "Lila" to "#7B1FA2",
    "Pink" to "#E91E63",
    "Braun" to "#6D4C41",
)

@Composable
fun ColorPickerDialog(
    initialHex: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val initialColors = remember(initialHex) {
        parseHexColors(initialHex).ifEmpty { listOf(Color(0xFFB0BEC5)) }
    }
    val stops = remember(initialHex) {
        mutableStateListOf<Color>().apply { addAll(initialColors) }
    }
    var mode by remember(initialHex) { mutableStateOf(colorValueMode(initialHex)) }
    var marbleIntensity by remember(initialHex) {
        mutableFloatStateOf(parseMarbleIntensity(initialHex))
    }
    var selectedIndex by remember(initialHex) { mutableIntStateOf(0) }
    val initialHsv = initialColors.first().toHsv()
    var hue by remember(initialHex) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(initialHex) { mutableFloatStateOf(initialHsv[1]) }
    var brightness by remember(initialHex) { mutableFloatStateOf(initialHsv[2]) }
    var alpha by remember(initialHex) { mutableFloatStateOf(initialColors.first().alpha) }
    val index = selectedIndex.coerceIn(0, stops.lastIndex)
    val selected = Color.hsv(hue, saturation, brightness).copy(alpha = alpha)
    val previewHex = when (mode) {
        ColorValueMode.MARBLE -> if (stops.size >= 2) {
            formatMarbleColors(stops[0], stops[1], marbleIntensity)
        } else {
            formatHexColor(selected)
        }
        ColorValueMode.GRADIENT -> if (stops.size > 1) {
            formatHexColors(stops)
        } else {
            formatHexColor(selected)
        }
        ColorValueMode.SOLID -> formatHexColor(selected)
    }
    val maxDialogHeight = (LocalConfiguration.current.screenHeightDp * 0.86f).dp

    fun selectStop(stopIndex: Int) {
        val safeIndex = stopIndex.coerceIn(0, stops.lastIndex)
        selectedIndex = safeIndex
        val hsv = stops[safeIndex].toHsv()
        hue = hsv[0]
        saturation = hsv[1]
        brightness = hsv[2]
        alpha = stops[safeIndex].alpha
    }

    GlassDialogWindow(onDismissRequest = onDismiss) {
        GlassDialogSurface(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = maxDialogHeight)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
            ) {
                Text(
                    text = "Farbe wählen",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .then(
                                    if (stops.any { it.alpha < 1f }) {
                                        Modifier.alphaCheckerboard(cellSize = 5.dp)
                                    } else {
                                        Modifier
                                    },
                                )
                                .colorValueBackground(previewHex)
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                    shape = CircleShape,
                                ),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (mode) {
                                    ColorValueMode.MARBLE -> "Marmor"
                                    ColorValueMode.GRADIENT -> "Verlauf"
                                    ColorValueMode.SOLID -> "Vorschau"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = previewHex,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    GlassSegmentedControl(
                        options = listOf("Einfarbig", "Verlauf", "Marmor"),
                        selectedIndex = when (mode) {
                            ColorValueMode.SOLID -> 0
                            ColorValueMode.GRADIENT -> 1
                            ColorValueMode.MARBLE -> 2
                        },
                        onSelect = { choice ->
                            when (choice) {
                                0 -> {
                                    while (stops.size > 1) stops.removeAt(stops.lastIndex)
                                    mode = ColorValueMode.SOLID
                                    selectStop(0)
                                }
                                1 -> {
                                    if (stops.size < 2) stops.add(selected)
                                    while (stops.size > MAX_GRADIENT_COLORS) {
                                        stops.removeAt(stops.lastIndex)
                                    }
                                    mode = ColorValueMode.GRADIENT
                                    selectStop(stops.lastIndex)
                                }
                                else -> {
                                    val base = stops.firstOrNull() ?: selected
                                    while (stops.size > 2) stops.removeAt(stops.lastIndex)
                                    if (stops.isEmpty()) stops.add(base)
                                    if (stops.size < 2) stops.add(defaultMarbleAccent(base))
                                    mode = ColorValueMode.MARBLE
                                    selectStop(1)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (mode != ColorValueMode.SOLID) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            stops.forEachIndexed { stopIndex, color ->
                                val isSelected = stopIndex == index
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .then(
                                                if (color.alpha < 1f) {
                                                    Modifier.alphaCheckerboard(cellSize = 4.dp)
                                                } else {
                                                    Modifier
                                                },
                                            )
                                            .background(color)
                                            .border(
                                                width = if (isSelected) 3.dp else 1.dp,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outline.copy(
                                                        alpha = 0.6f,
                                                    )
                                                },
                                                shape = CircleShape,
                                            )
                                            .semantics {
                                                contentDescription = when {
                                                    mode == ColorValueMode.MARBLE &&
                                                        stopIndex == 0 -> "Grundfarbe"
                                                    mode == ColorValueMode.MARBLE -> "Akzentfarbe"
                                                    else -> "Verlaufsfarbe ${stopIndex + 1}"
                                                }
                                            }
                                            .clickable { selectStop(stopIndex) },
                                    )
                                    if (mode == ColorValueMode.MARBLE) {
                                        Text(
                                            text = if (stopIndex == 0) "Grund" else "Akzent",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            if (mode == ColorValueMode.GRADIENT &&
                                stops.size < MAX_GRADIENT_COLORS
                            ) {
                                IconButton(
                                    onClick = {
                                        stops.add(selected)
                                        selectStop(stops.lastIndex)
                                    },
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Farbe hinzufügen")
                                }
                            }
                            if (mode == ColorValueMode.GRADIENT && stops.size > 1) {
                                IconButton(
                                    onClick = {
                                        stops.removeAt(index)
                                        selectStop(index.coerceAtMost(stops.lastIndex))
                                    },
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Farbe entfernen")
                                }
                            }
                        }
                        if (mode == ColorValueMode.MARBLE) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Akzentstärke ${(marbleIntensity * 100).roundToInt()} %",
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Slider(
                                value = marbleIntensity,
                                onValueChange = { marbleIntensity = it },
                                valueRange = 0f..1f,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Sättigung (x) und Helligkeit (y)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .pointerInput(index) {
                                awaitEachGesture {
                                    val down = awaitFirstDown()

                                    fun apply(position: Offset) {
                                        val newSaturation =
                                            (position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        val newBrightness =
                                            (1f - position.y / size.height.toFloat())
                                                .coerceIn(0f, 1f)
                                        saturation = newSaturation
                                        brightness = newBrightness
                                        stops[index] = Color.hsv(
                                            hue,
                                            newSaturation,
                                            newBrightness,
                                        ).copy(alpha = alpha)
                                    }

                                    apply(down.position)
                                    down.consume()
                                    drag(down.id) { change ->
                                        apply(change.position)
                                        change.consume()
                                    }
                                }
                            },
                    ) {
                        drawRect(
                            Brush.horizontalGradient(
                                listOf(Color.White, Color.hsv(hue, 1f, 1f)),
                            ),
                        )
                        drawRect(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black),
                            ),
                        )
                        val center = Offset(
                            x = saturation * size.width,
                            y = (1f - brightness) * size.height,
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 9.dp.toPx(),
                            center = center,
                            style = Stroke(width = 3.dp.toPx()),
                        )
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.55f),
                            radius = 10.5.dp.toPx(),
                            center = center,
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Farbton
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .pointerInput(index) {
                                awaitEachGesture {
                                    val down = awaitFirstDown()

                                    fun apply(position: Offset) {
                                        val newHue = (position.x / size.width.toFloat() * 360f)
                                            .coerceIn(0f, 359.99f)
                                        hue = newHue
                                        stops[index] = Color.hsv(
                                            newHue,
                                            saturation,
                                            brightness,
                                        ).copy(alpha = alpha)
                                    }

                                    apply(down.position)
                                    down.consume()
                                    drag(down.id) { change ->
                                        apply(change.position)
                                        change.consume()
                                    }
                                }
                            },
                    ) {
                        drawRect(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Red,
                                    Color.Yellow,
                                    Color.Green,
                                    Color.Cyan,
                                    Color.Blue,
                                    Color.Magenta,
                                    Color.Red,
                                ),
                            ),
                        )
                        val x = hue / 360f * size.width
                        drawCircle(
                            color = Color.White,
                            radius = 7.dp.toPx(),
                            center = Offset(x, size.height / 2f),
                            style = Stroke(width = 2.dp.toPx()),
                        )
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.45f),
                            radius = 8.dp.toPx(),
                            center = Offset(x, size.height / 2f),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "Deckkraft ${(alpha * 100).roundToInt()} %",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Slider(
                        value = alpha,
                        onValueChange = { value ->
                            alpha = value
                            stops[index] = Color.hsv(hue, saturation, brightness)
                                .copy(alpha = value)
                        },
                        valueRange = 0f..1f,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "Schnellauswahl",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(Modifier.height(6.dp))
                    filamentPresets.chunked(8).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            row.forEach { (name, hex) ->
                                val preset = parseHexColor(hex) ?: Color.Gray
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .background(preset)
                                        .border(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.outline.copy(
                                                alpha = 0.5f,
                                            ),
                                            shape = CircleShape,
                                        )
                                        .semantics { contentDescription = name }
                                        .clickable(onClickLabel = name) {
                                            val presetHsv = preset.toHsv()
                                            hue = presetHsv[0]
                                            saturation = presetHsv[1]
                                            brightness = presetHsv[2]
                                            stops[index] = preset.copy(alpha = alpha)
                                        },
                                )
                            }
                            repeat(8 - row.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }

                Spacer(Modifier.height(14.dp))
                DialogActions(
                    dismissText = "Abbrechen",
                    confirmText = "Übernehmen",
                    onDismiss = onDismiss,
                    onConfirm = {
                        onConfirm(
                            when (mode) {
                                ColorValueMode.MARBLE -> if (stops.size >= 2) {
                                    formatMarbleColors(stops[0], stops[1], marbleIntensity)
                                } else {
                                    formatHexColor(stops.first())
                                }
                                ColorValueMode.GRADIENT -> if (stops.size > 1) {
                                    formatHexColors(stops)
                                } else {
                                    formatHexColor(stops.first())
                                }
                                ColorValueMode.SOLID -> formatHexColor(stops.first())
                            },
                        )
                    },
                )
            }
        }
    }
}

private fun Color.toHsv(): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(toArgb(), hsv)
    return hsv
}

/** Sinnvoller Akzent beim Wechsel zu Marmor: dunkel auf hell, hell auf dunkel. */
private fun defaultMarbleAccent(base: Color): Color =
    if (base.luminance() > 0.5f) Color(0xFF37474F) else Color(0xFFECEFF1)
