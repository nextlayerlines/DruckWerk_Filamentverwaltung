package de.druckwerk.filament.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.data.dateLikePrice
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

/** Höchstzahl der Farben in einem Verlauf. */
internal const val MAX_GRADIENT_COLORS = 3

/** Standardstärke der Akzentsprenkel bei Marmor. */
internal const val DEFAULT_MARBLE_INTENSITY = 0.5f

/** Kennzeichnet einen Marmorwert aus Grund- und Akzentfarbe. */
private const val MARBLE_PREFIX = "marmor:"

/** Trennt mehrere HEX-Werte in einem Feld, z. B. „#FF0000, #0000FF“. */
private val COLOR_VALUE_SEPARATORS = Regex("[\\s,;/|]+")

/** Aufbau eines Farbwerts im Feld „Farbe HEX“. */
enum class ColorValueMode { SOLID, GRADIENT, MARBLE }

private fun hasMarblePrefix(hex: String): Boolean =
    hex.trim().startsWith(MARBLE_PREFIX, ignoreCase = true)

private fun withoutMarblePrefix(hex: String): String {
    val trimmed = hex.trim()
    return if (trimmed.startsWith(MARBLE_PREFIX, ignoreCase = true)) {
        trimmed.substring(MARBLE_PREFIX.length)
    } else {
        trimmed
    }
}

/** Farbteil eines Werts; bei Marmor ohne die angehängte Akzentstärke. */
private fun colorPart(hex: String): String {
    val raw = withoutMarblePrefix(hex)
    return if (hasMarblePrefix(hex)) raw.substringBefore('@') else raw
}

/**
 * Liest die Akzentstärke eines Marmorwerts als 0–1. Werte ohne Angabe
 * (ältere Einträge) verwenden [DEFAULT_MARBLE_INTENSITY].
 */
fun parseMarbleIntensity(hex: String): Float {
    if (!hasMarblePrefix(hex)) return DEFAULT_MARBLE_INTENSITY
    val raw = withoutMarblePrefix(hex)
    val at = raw.lastIndexOf('@')
    if (at < 0) return DEFAULT_MARBLE_INTENSITY
    val value = raw.substring(at + 1).trim().removeSuffix("%").toFloatOrNull()
        ?: return DEFAULT_MARBLE_INTENSITY
    return (value / 100f).coerceIn(0f, 1f)
}

private fun isValidMarbleIntensity(hex: String): Boolean {
    if (!hasMarblePrefix(hex)) return true
    val raw = withoutMarblePrefix(hex)
    val at = raw.lastIndexOf('@')
    if (at < 0) return true
    val value = raw.substring(at + 1).trim().removeSuffix("%").toFloatOrNull()
        ?: return false
    return value in 0f..100f
}

/**
 * Liest eine einzelne Farbe, einen Verlauf oder einen Marmorwert aus einem
 * Feld. Mehrere Werte werden durch Komma, Semikolon, Schrägstrich oder
 * Leerzeichen getrennt. Liefert höchstens [MAX_GRADIENT_COLORS] Farben.
 */
fun parseHexColors(hex: String): List<Color> =
    colorPart(hex)
        .split(COLOR_VALUE_SEPARATORS)
        .asSequence()
        .filter { it.isNotBlank() }
        .mapNotNull(::parseHexToken)
        .take(MAX_GRADIENT_COLORS)
        .toList()

/** Erste Farbe eines Werts; `null`, wenn kein gültiger HEX-Wert vorliegt. */
fun parseHexColor(hex: String): Color? = parseHexColors(hex).firstOrNull()

/** Erkennt, ob ein Feld eine Einzelfarbe, einen Verlauf oder Marmor enthält. */
fun colorValueMode(hex: String): ColorValueMode {
    val colors = parseHexColors(hex)
    return when {
        hasMarblePrefix(hex) && colors.size == 2 -> ColorValueMode.MARBLE
        colors.size > 1 -> ColorValueMode.GRADIENT
        else -> ColorValueMode.SOLID
    }
}

/**
 * Prüft ein Feld mit einer Farbe, einem Verlauf aus zwei bis drei Farben oder
 * einem Marmorwert aus Grund- und Akzentfarbe samt optionaler Akzentstärke.
 */
fun isValidColorValue(hex: String): Boolean {
    val marble = hasMarblePrefix(hex)
    if (!marble && hex.contains('@')) return false
    if (marble && !isValidMarbleIntensity(hex)) return false
    val tokens = colorPart(hex)
        .split(COLOR_VALUE_SEPARATORS)
        .filter { it.isNotBlank() }
    if (tokens.isEmpty()) return false
    if (marble) {
        if (tokens.size != 2) return false
    } else if (tokens.size > MAX_GRADIENT_COLORS) {
        return false
    }
    return tokens.all { parseHexToken(it) != null }
}

private fun parseHexToken(token: String): Color? {
    val clean = token.trim().removePrefix("#")
    if (clean.length != 3 && clean.length != 6 && clean.length != 8) return null
    val expanded = if (clean.length == 3) {
        clean.map { "$it$it" }.joinToString("")
    } else {
        clean
    }
    if (!expanded.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
    return try {
        val value = expanded.toLong(16)
        Color(if (expanded.length == 6) value or 0xFF000000L else value)
    } catch (_: NumberFormatException) {
        null
    }
}

/** HEX-Schreibweise einer Farbe; Transparenz nur bei Alpha < 255 als #AARRGGBB. */
fun formatHexColor(color: Color): String {
    val argb = color.toArgb()
    val alpha = (argb ushr 24) and 0xFF
    return if (alpha == 0xFF) {
        String.format(Locale.US, "#%06X", argb and 0xFFFFFF)
    } else {
        String.format(Locale.US, "#%08X", argb)
    }
}

/** Mehrere Farben als ein Feldwert, z. B. „#FF0000, #0000FF“. */
fun formatHexColors(colors: List<Color>): String =
    colors.joinToString(", ") { formatHexColor(it) }

/**
 * Marmor aus Grund- und Akzentfarbe samt Akzentstärke, z. B.
 * „marmor:#F5F5F5, #333333@50“.
 */
fun formatMarbleColors(
    base: Color,
    accent: Color,
    intensity: Float = DEFAULT_MARBLE_INTENSITY,
): String {
    val percent = (intensity.coerceIn(0f, 1f) * 100f).roundToInt()
    return MARBLE_PREFIX + formatHexColors(listOf(base, accent)) + "@$percent"
}

/** Helligkeit eines Werts (für die Lesbarkeit von Text auf Farbkarten). */
fun colorValueLuminance(hex: String): Float? {
    val colors = parseHexColors(hex)
    if (colors.isEmpty()) return null
    if (colorValueMode(hex) == ColorValueMode.MARBLE && colors.size >= 2) {
        // Die Grundfarbe bestimmt den Eindruck; der Akzent ist nur beigemischt.
        return colors[0].luminance() * 0.75f + colors[1].luminance() * 0.25f
    }
    return colors.map { it.luminance() }.average().toFloat()
}

/**
 * Schachbrett hinter halbtransparenten Farben. Wird nur bei Alpha < 255
 * eingeblendet, damit eine deckende Farbe unverändert aussieht.
 */
fun Modifier.alphaCheckerboard(cellSize: Dp = 8.dp): Modifier = drawBehind {
    val cell = cellSize.toPx().coerceAtLeast(1f)
    val light = Color(0xFFEDEDED)
    val dark = Color(0xFFCFCFCF)
    var y = 0f
    var row = 0
    while (y < size.height) {
        var x = 0f
        var column = row
        while (x < size.width) {
            drawRect(
                color = if (column % 2 == 0) light else dark,
                topLeft = Offset(x, y),
                size = Size(
                    width = (size.width - x).coerceAtMost(cell),
                    height = (size.height - y).coerceAtMost(cell),
                ),
            )
            x += cell
            column++
        }
        y += cell
        row++
    }
}

/**
 * Füllt eine Fläche mit dem Farbwert: einfarbig, als Verlauf oder als Marmor
 * aus Grundfarbe mit deterministischen Akzentsprenkeln.
 */
fun Modifier.colorValueBackground(hex: String): Modifier = drawBehind {
    val colors = parseHexColors(hex)
    if (colors.isEmpty()) return@drawBehind
    if (colorValueMode(hex) == ColorValueMode.MARBLE && colors.size >= 2) {
        drawRect(colors[0])
        drawMarbleSpecks(
            base = colors[0],
            accent = colors[1],
            intensity = parseMarbleIntensity(hex),
        )
    } else if (colors.size == 1) {
        drawRect(colors[0])
    } else {
        drawRect(Brush.linearGradient(colors))
    }
}

/**
 * Zeichnet feine, unregelmäßig verteilte Sprenkel. Das Muster hängt nur von
 * den Farben und der Akzentstärke ab und bleibt in allen Ansichten gleich.
 */
private fun DrawScope.drawMarbleSpecks(
    base: Color,
    accent: Color,
    intensity: Float,
) {
    val strength = intensity.coerceIn(0f, 1f)
    if (strength <= 0f) return

    val random = Random((base.toArgb() * 31) xor accent.toArgb())
    val cell = 5.dp.toPx().coerceAtLeast(2f)
    val density = 0.8f * strength
    val radiusScale = 0.6f + 0.8f * strength
    val opacity = 0.35f + 0.65f * strength

    var y = -cell
    while (y < size.height + cell) {
        var x = -cell
        while (x < size.width + cell) {
            if (random.nextFloat() < density) {
                val center = Offset(
                    x = x + random.nextFloat() * cell,
                    y = y + random.nextFloat() * cell,
                )
                val radius = cell * (0.05f + random.nextFloat() * 0.12f) * radiusScale
                drawCircle(
                    color = accent.copy(
                        alpha = accent.alpha *
                            (0.45f + random.nextFloat() * 0.55f) * opacity,
                    ),
                    radius = radius,
                    center = center,
                )
            }
            x += cell
        }
        y += cell
    }

    // Einzelne größere Flocken, damit das Muster nicht zu gleichmäßig wirkt.
    val flakeCell = cell * 2.6f
    val flakeDensity = 0.25f * strength
    var flakeY = 0f
    while (flakeY < size.height) {
        var flakeX = 0f
        while (flakeX < size.width) {
            if (random.nextFloat() < flakeDensity) {
                val center = Offset(
                    x = flakeX + random.nextFloat() * flakeCell,
                    y = flakeY + random.nextFloat() * flakeCell,
                )
                val radius = cell * (0.16f + random.nextFloat() * 0.2f) * radiusScale
                drawCircle(
                    color = accent.copy(
                        alpha = accent.alpha *
                            (0.35f + random.nextFloat() * 0.45f) * opacity,
                    ),
                    radius = radius,
                    center = center,
                )
            }
            flakeX += flakeCell
        }
        flakeY += flakeCell
    }
}

/** `true`, wenn mindestens eine Farbe des Werts transparent ist. */
fun hasTransparency(hex: String): Boolean =
    parseHexColors(hex).any { it.alpha < 1f }

fun formatGrams(value: Int?): String = value?.let { "$it g" } ?: "–"

fun formatMeters(value: Double?): String =
    value?.let { String.format(Locale.GERMAN, "%.2f m", it) } ?: "–"

fun formatTemperature(min: Int?, max: Int?): String = when {
    min != null && max != null -> "$min – $max °C"
    min != null -> "ab $min °C"
    max != null -> "bis $max °C"
    else -> "–"
}

/**
 * Düsentemperatur inklusive High-Speed-Werten in Klammern,
 * z. B. „205 (215) °C – 215 (245) °C“.
 */
fun formatNozzleTemperature(
    min: Int?,
    max: Int?,
    fastMin: Int?,
    fastMax: Int?,
): String {
    if (fastMin == null && fastMax == null) return formatTemperature(min, max)

    fun endpoint(base: Int?, fast: Int?): String? {
        val main = base ?: fast ?: return null
        val extra = if (base != null && fast != null) " ($fast)" else ""
        return "$main$extra"
    }

    val low = endpoint(min, fastMin)
    val high = endpoint(max, fastMax)
    return when {
        low != null && high != null -> "$low °C – $high °C"
        low != null -> "ab $low °C"
        high != null -> "bis $high °C"
        else -> "–"
    }
}

/** Restgewicht mit Restlänge, z. B. „274 g (87,63 m)“. */
fun formatRest(grams: Int?, meters: Double?): String {
    val weight = grams?.let { "$it g" }
    val length = meters?.let { String.format(Locale.GERMAN, "%.2f m", it) }
    return when {
        weight != null && length != null -> "$weight ($length)"
        weight != null -> weight
        length != null -> length
        else -> "–"
    }
}

fun formatDensity(value: Double?): String =
    value?.let { String.format(Locale.GERMAN, "%.2f g/cm³", it) } ?: "–"

/** Druckgeschwindigkeit, z. B. „50 mm/s“. */
fun formatSpeed(value: Int?): String = value?.let { "$it mm/s" } ?: "–"

/** Geschwindigkeitsbereich, z. B. „150 – 200 mm/s“. */
fun formatSpeedRange(min: Int?, max: Int?): String = when {
    min != null && max != null -> "$min – $max mm/s"
    min != null -> "ab $min mm/s"
    max != null -> "bis $max mm/s"
    else -> "–"
}

/**
 * Druckgeschwindigkeit inklusive Schnell-Werten in Klammern,
 * z. B. „150 (250) mm/s – 180 (300) mm/s“.
 */
fun formatPrintSpeed(
    min: Int?,
    max: Int?,
    fastMin: Int?,
    fastMax: Int?,
): String {
    if (fastMin == null && fastMax == null) return formatSpeedRange(min, max)

    fun endpoint(base: Int?, fast: Int?): String? {
        val main = base ?: fast ?: return null
        val extra = if (base != null && fast != null) " ($fast)" else ""
        return "$main$extra"
    }

    val low = endpoint(min, fastMin)
    val high = endpoint(max, fastMax)
    return when {
        low != null && high != null -> "$low mm/s – $high mm/s"
        low != null -> "ab $low mm/s"
        high != null -> "bis $high mm/s"
        else -> "–"
    }
}

/**
 * Preis in deutscher Schreibweise, z. B. „12,99 €“. Nimmt auch Werte mit
 * Punkt, Tausenderpunkt oder angehängtem Eurozeichen entgegen.
 */
fun formatPrice(raw: String): String {
    val number = priceValue(raw) ?: return raw.trim().ifBlank { "–" }
    return String.format(Locale.GERMAN, "%,.2f €", number)
}

/**
 * Liest einen Preis als Zahl. Nimmt deutsche und englische Schreibweise,
 * Tausenderpunkte sowie ein angehängtes Eurozeichen entgegen. Wurde ein Preis
 * ohne Komma (z. B. „7.04“) von Google Sheets als Datum gespeichert, wird der
 * Tag als Vorkomma- und der Monat als Nachkommateil gelesen (7. April → 7,04).
 */
fun priceValue(raw: String): Double? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null

    dateLikePrice(trimmed)?.let { return it.value }

    val cleaned = trimmed
        .replace("€", "")
        .replace("EUR", "", ignoreCase = true)
        .replace(" ", "")
        .replace("\u00A0", "")
    if (cleaned.isEmpty()) return null

    val normalized = when {
        cleaned.contains(',') && cleaned.contains('.') ->
            cleaned.replace(".", "").replace(',', '.')
        cleaned.contains(',') -> cleaned.replace(',', '.')
        else -> cleaned
    }
    return normalized.toDoubleOrNull()?.takeIf { it >= 0 }
}

/** Geldbetrag für die Statistik, z. B. „1.234,56 €“. */
fun formatEuro(value: Double?): String =
    value?.let { String.format(Locale.GERMAN, "%,.2f €", it) } ?: "–"

/** Kompakte Geldangabe ohne Nachkommastellen, z. B. „1.235 €“. */
fun formatEuroShort(value: Double?): String =
    value?.let { String.format(Locale.GERMAN, "%,.0f €", it) } ?: "–"

/** Drucker und Slot als eine Zeile, z. B. „P1 · AMS 2“. */
fun Spool.printerLine(): String = listOfNotNull(
    printer.takeIf { it.isNotBlank() },
    printerSlot.takeIf { it.isNotBlank() },
).joinToString(" · ")

fun Spool.locationLine(): String {
    val parts = buildList {
        if (location.isNotBlank()) add(location)
        if (shelf.isNotBlank()) add("Regal $shelf")
        if (compartment.isNotBlank()) add("Fach $compartment")
    }
    return parts.joinToString(" · ").ifBlank { "Kein Lagerort" }
}

fun Spool.shortMeta(): String = buildList {
    if (manufacturer.isNotBlank()) add(manufacturer)
    if (articleNumber.isNotBlank()) add(articleNumber)
}.joinToString(" · ")
