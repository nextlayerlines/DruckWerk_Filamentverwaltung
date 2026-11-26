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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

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
    val initial = parseHexColor(initialHex) ?: Color(0xFFB0BEC5)
    val initialHsv = remember(initialHex) { initial.toHsv() }

    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var brightness by remember { mutableFloatStateOf(initialHsv[2]) }
    var hexInput by remember { mutableStateOf(initial.toHex()) }

    val selected = Color.hsv(hue, saturation, brightness)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        title = { Text("Farbe wählen") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(selected)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                shape = CircleShape,
                            ),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Vorschau",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = selected.toHex(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                // Sättigung (x) und Helligkeit (y)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown()

                                fun apply(position: Offset) {
                                    saturation = (position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    brightness = (1f - position.y / size.height.toFloat()).coerceIn(0f, 1f)
                                    hexInput = Color.hsv(hue, saturation, brightness).toHex()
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

                // Farbton
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown()

                                fun apply(position: Offset) {
                                    hue = (position.x / size.width.toFloat() * 360f)
                                        .coerceIn(0f, 359.99f)
                                    hexInput = Color.hsv(hue, saturation, brightness).toHex()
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

                Text(
                    text = "Schnellauswahl",
                    style = MaterialTheme.typography.labelLarge,
                )
                filamentPresets.chunked(8).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { (name, hex) ->
                            val preset = parseHexColor(hex) ?: Color.Gray
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(preset)
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                        shape = CircleShape,
                                    )
                                    .semantics { contentDescription = name }
                                    .clickable(onClickLabel = name) {
                                        val hsv = preset.toHsv()
                                        hue = hsv[0]
                                        saturation = hsv[1]
                                        brightness = hsv[2]
                                        hexInput = preset.toHex()
                                    },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { text ->
                        hexInput = text.uppercase()
                        parseHexColor(text)?.let { color ->
                            val hsv = color.toHsv()
                            hue = hsv[0]
                            saturation = hsv[1]
                            brightness = hsv[2]
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Hex-Wert") },
                    singleLine = true,
                    supportingText = { Text("z. B. #F8DE00") },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(Color.hsv(hue, saturation, brightness).toHex())
                },
            ) {
                Text("Übernehmen")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        },
    )
}

private fun Color.toHsv(): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(toArgb(), hsv)
    return hsv
}

private fun Color.toHex(): String =
    String.format(Locale.US, "#%06X", 0xFFFFFF and toArgb())
