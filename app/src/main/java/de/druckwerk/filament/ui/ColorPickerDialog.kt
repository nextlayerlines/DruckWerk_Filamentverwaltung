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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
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

    Dialog(onDismissRequest = onDismiss) {
        GlassDialogSurface {
            Column(
                modifier = Modifier
                    .heightIn(max = 700.dp)
                    .padding(horizontal = 22.dp, vertical = 20.dp),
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

                Spacer(Modifier.height(10.dp))

                // Sättigung (x) und Helligkeit (y)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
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

                Spacer(Modifier.height(10.dp))

                // Farbton
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .clip(RoundedCornerShape(12.dp))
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

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "Schnellauswahl",
                    style = MaterialTheme.typography.labelLarge,
                )
                Spacer(Modifier.height(6.dp))
                filamentPresets.chunked(6).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                        repeat(6 - row.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }

                Spacer(Modifier.height(2.dp))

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
                    placeholder = { Text("z. B. #F8DE00") },
                    singleLine = true,
                )
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Abbrechen")
                    }
                    Button(
                        onClick = {
                            onConfirm(Color.hsv(hue, saturation, brightness).toHex())
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Übernehmen")
                    }
                }
            }
        }
    }
}

private fun Color.toHsv(): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(toArgb(), hsv)
    return hsv
}

private fun Color.toHex(): String =
    String.format(Locale.US, "#%06X", 0xFFFFFF and toArgb())
