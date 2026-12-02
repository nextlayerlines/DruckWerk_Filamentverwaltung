package de.druckwerk.filament.ui

import androidx.compose.ui.graphics.toArgb

/**
 * Hex-Farbe (#RGB, #RRGGBB oder #AARRGGBB) als Rot-/Grün-/Blau-Anteile 0–255.
 * Bei einem Verlauf zählt die erste Farbe; Alpha wird ignoriert. Liefert
 * `null` bei unbekannten Werten.
 */
internal fun hexToRgb(hex: String): IntArray? {
    val argb = parseHexColors(hex).firstOrNull()?.toArgb() ?: return null
    return intArrayOf(
        (argb shr 16) and 0xFF,
        (argb shr 8) and 0xFF,
        argb and 0xFF,
    )
}

/** Graustufen stehen hinter allen bunten Farben. */
private const val GRAY_ORDER_BASE = 400f

/**
 * Sortierschlüssel für den Farbverlauf: bunte Farben nach Farbton (0–360,
 * Rot → Gelb → Grün → Cyan → Blau → Violett), danach Grautöne von dunkel
 * nach hell. Unbekannte oder leere Werte landen ganz am Ende.
 */
internal fun colorHueOrder(hex: String): Float {
    val rgb = hexToRgb(hex) ?: return Float.MAX_VALUE
    val r = rgb[0] / 255f
    val g = rgb[1] / 255f
    val b = rgb[2] / 255f
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    if (delta < 0.02f) {
        return GRAY_ORDER_BASE + max * 100f
    }
    val hue = when {
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }
    return if (hue < 0f) hue + 360f else hue
}
