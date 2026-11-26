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
    if (spoolWeight != null) {
        if (measured < spoolWeight) {
            return WeightCheck.Warn(
                "Der Messwert liegt unter dem Gewicht der leeren Spule " +
                    "(${spoolWeight} g).",
            )
        }

        val fillWeight = spool.fillWeight
        if (fillWeight != null && fillWeight > 0) {
            val fullWeight = spoolWeight + fillWeight
            val tolerance = maxOf(50, fillWeight / 10)
            if (measured > fullWeight + tolerance) {
                return WeightCheck.Warn(
                    "Der Messwert liegt über der vollen Spule " +
                        "(${spoolWeight} g + ${fillWeight} g = ${fullWeight} g).",
                )
            }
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
