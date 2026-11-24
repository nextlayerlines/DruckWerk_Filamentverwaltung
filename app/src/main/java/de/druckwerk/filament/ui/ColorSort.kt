package de.druckwerk.filament.ui

/**
 * Hex-Farbe (#RGB, #RRGGBB oder #AARRGGBB) als Rot-/Grün-/Blau-Anteile 0–255.
 * Alpha wird ignoriert. Liefert `null` bei unbekannten Werten.
 */
internal fun hexToRgb(hex: String): IntArray? {
    val clean = hex.trim().removePrefix("#")
    val digits = when (clean.length) {
        3 -> clean.map { "$it$it" }.joinToString("")
        6 -> clean
        8 -> clean.substring(2)
        else -> return null
    }
    if (!digits.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
    val value = digits.toLongOrNull(16) ?: return null
    return intArrayOf(
        ((value shr 16) and 0xFF).toInt(),
        ((value shr 8) and 0xFF).toInt(),
        (value and 0xFF).toInt(),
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
