package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool

/** Ergebnis der Plausibilitätsprüfung eines neuen Messwerts. */
sealed interface WeightCheck {
    /** Kein Wert eingegeben – der Messwert wird wie bisher geleert. */
    data object Empty : WeightCheck

    /** 0 g oder weniger: Es soll gefragt werden, ob die Spule gelöscht wird. */
    data object Delete : WeightCheck

    /** Wert ist plausibel. */
    data object Ok : WeightCheck

    /** Wert ist auffällig, kann aber nach Bestätigung gespeichert werden. */
    data class Warn(val message: String) : WeightCheck
}

/**
 * Gewicht einer vollen Spule: Leerspule plus Füllgewicht.
 *
 * @property total Gesamtgewicht der vollen Spule.
 * @property fill Füllgewicht (netto).
 * @property assumed true, wenn das Füllgewicht nicht in der Tabelle steht und
 *   1 kg angenommen wurde (wie beim Füllstandsbalken).
 */
data class FullWeight(
    val total: Int,
    val fill: Int,
    val assumed: Boolean,
)

/** Angenommenes Füllgewicht, wenn in der Tabelle keins steht. */
const val ASSUMED_FILL_WEIGHT = 1000

/**
 * Toleranz auf das Füllgewicht: höchstens 50 g bzw. 10 %.
 * Für eine 1,1-kg-Spule sind das 50 g, für sehr leichte Spulen entsprechend
 * weniger – so schlägt die Prüfung bei einem klaren Tippfehler an, ohne
 * normale Fertigungs- und Waagetoleranzen zu melden.
 */
fun weightTolerance(fillWeight: Int): Int =
    minOf(50, (fillWeight / 10).coerceAtLeast(10))

/**
 * Erwartetes Gewicht der vollen Spule oder null, wenn es sich nicht
 * abschätzen lässt.
 *
 * Steht kein Füllgewicht in der Tabelle, werden – wie beim Füllstandsbalken –
 * 1000 g angenommen. Das gilt aber nur, solange der bisherige Messwert diese
 * Annahme nicht widerlegt (z. B. bei 2-kg-Spulen); sonst bleibt es bei der
 * Prüfung gegen den bisherigen Messwert.
 */
fun expectedFullWeight(spool: Spool): FullWeight? {
    val spoolWeight = spool.spoolWeight ?: return null
    val fillWeight = spool.fillWeight?.takeIf { it > 0 }
    if (fillWeight != null) {
        return FullWeight(total = spoolWeight + fillWeight, fill = fillWeight, assumed = false)
    }

    val assumed = FullWeight(
        total = spoolWeight + ASSUMED_FILL_WEIGHT,
        fill = ASSUMED_FILL_WEIGHT,
        assumed = true,
    )
    val previous = spool.measuredWeight
    if (previous != null && previous > assumed.total + weightTolerance(assumed.fill)) {
        return null
    }
    return assumed
}

/**
 * Prüft einen neuen Messwert auf typische Tippfehler:
 *  - weniger als die leere Spule,
 *  - mehr als die volle Spule (Leerspule + Füllgewicht, mit Toleranz),
 *  - höher als der bisherige Messwert (Spulen werden beim Drucken leichter).
 */
fun checkMeasuredWeight(spool: Spool, measured: Int?): WeightCheck {
    if (measured == null) return WeightCheck.Empty
    if (measured <= 0) return WeightCheck.Delete

    if (measured > 10_000) {
        return WeightCheck.Warn(
            "Der Messwert ist mit ${measured} g ungewöhnlich hoch.",
        )
    }

    val spoolWeight = spool.spoolWeight
    if (spoolWeight != null && measured < spoolWeight) {
        return WeightCheck.Warn(
            "Der Messwert liegt unter dem Gewicht der leeren Spule " +
                "(${spoolWeight} g).",
        )
    }

    val full = expectedFullWeight(spool)
    if (full != null) {
        val tolerance = weightTolerance(full.fill)
        if (measured > full.total + tolerance) {
            val message = if (full.assumed) {
                "Der Messwert liegt über der vollen Spule " +
                    "(geschätzt ${full.total} g, Toleranz ${tolerance} g)."
            } else {
                "Der Messwert liegt über der vollen Spule " +
                    "(${spoolWeight} g + ${full.fill} g = ${full.total} g, " +
                    "Toleranz ${tolerance} g)."
            }
            return WeightCheck.Warn(message)
        }
    }

    val previous = spool.measuredWeight
    if (previous != null && previous > 0 && measured > previous + 50) {
        return WeightCheck.Warn(
            "Der neue Messwert ist höher als der bisherige (${previous} g). " +
                "Spulen werden beim Drucken leichter.",
        )
    }

    return WeightCheck.Ok
}
