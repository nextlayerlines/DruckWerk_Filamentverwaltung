package de.druckwerk.filament.data

/**
 * Schriftgröße der App, unabhängig von der Systemschrift.
 *
 * Gespeichert wird ein Prozentwert in 5-%-Schritten zwischen 80 und 150.
 * 100 % bedeutet: genauso groß wie die Systemschrift. Die Einstellung wirkt
 * nur in dieser App und verändert die Systemschrift nicht.
 */
object UiTextScale {
    const val MIN_PERCENT = 80
    const val MAX_PERCENT = 150
    const val STEP_PERCENT = 5
    const val DEFAULT_PERCENT = 100

    /** Begrenzt auf den erlaubten Bereich und rundet auf volle 5-%-Schritte. */
    fun normalize(percent: Int): Int {
        val clamped = percent.coerceIn(MIN_PERCENT, MAX_PERCENT)
        return (clamped + STEP_PERCENT / 2) / STEP_PERCENT * STEP_PERCENT
    }

    /** Faktor für die Schrift (1.0 = Systemschrift). */
    fun scale(percent: Int): Float = normalize(percent) / 100f

    /** Beschriftung für die Einstellungen, z. B. „90 %". */
    fun label(percent: Int): String = "${normalize(percent)} %"
}
