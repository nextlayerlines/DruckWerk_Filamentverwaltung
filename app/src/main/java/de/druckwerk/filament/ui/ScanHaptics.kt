package de.druckwerk.filament.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import de.druckwerk.filament.data.ScanVibration

/** Dauer eines einzelnen Vibrationsimpulses in Millisekunden. */
private const val SCAN_VIBRATION_MS = 55L

/** Pause zwischen den beiden Impulsen des Fehlermusters. */
private const val SCAN_FAILURE_PAUSE_MS = 90L

/**
 * Erfolgsmuster: ein kurzer Impuls – beim Erkennen einer ID und nach einem
 * erfolgreichen NFC-Schreibvorgang.
 */
internal fun scanSuccessPattern(): LongArray = longArrayOf(0L, SCAN_VIBRATION_MS)

/**
 * Fehlermuster: zwei kurze Impulse mit Pause. Dadurch unterscheidet sich ein
 * fehlgeschlagener NFC-Schreibvorgang auch ohne Amplitudensteuerung hörbar
 * bzw. spürbar vom Erfolg.
 */
internal fun scanFailurePattern(): LongArray =
    longArrayOf(0L, SCAN_VIBRATION_MS, SCAN_FAILURE_PAUSE_MS, SCAN_VIBRATION_MS)

/**
 * Löst die eingestellte Erfolgs-Vibration aus. Fehlt ein Vibrator (z. B. auf
 * Tablets), passiert nichts.
 */
internal fun vibrateForScan(context: Context, strength: ScanVibration) {
    vibratePattern(context, strength, scanSuccessPattern())
}

/** Löst das Fehlermuster bei einem fehlgeschlagenen NFC-Schreibvorgang aus. */
internal fun vibrateForNfcFailure(context: Context, strength: ScanVibration) {
    vibratePattern(context, strength, scanFailurePattern())
}

private fun vibratePattern(
    context: Context,
    strength: ScanVibration,
    timings: LongArray,
) {
    val vibrator = context.scanVibrator() ?: return
    if (!vibrator.hasVibrator()) return
    val effect = if (vibrator.hasAmplitudeControl()) {
        // Gerade Indizes sind Pausen, ungerade Indizes die Impulse.
        val amplitudes = IntArray(timings.size) { index ->
            if (index % 2 == 0) 0 else strength.amplitude
        }
        VibrationEffect.createWaveform(timings, amplitudes, -1)
    } else {
        // Ältere Geräte ohne Amplitudensteuerung: Muster mit Standardstärke.
        VibrationEffect.createWaveform(timings, -1)
    }
    runCatching { vibrator.vibrate(effect) }
}

private fun Context.scanVibrator(): Vibrator? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
            ?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

/**
 * Liefert eine stabile Funktion, die die eingestellte Erfolgs-Vibration
 * auslöst. Änderungen an der Einstellung wirken sofort.
 */
@Composable
internal fun rememberScanVibration(strength: ScanVibration): () -> Unit {
    val context = LocalContext.current
    return remember(context, strength) {
        { vibrateForScan(context, strength) }
    }
}

/** Liefert eine stabile Funktion für das NFC-Fehlermuster. */
@Composable
internal fun rememberNfcFailureVibration(strength: ScanVibration): () -> Unit {
    val context = LocalContext.current
    return remember(context, strength) {
        { vibrateForNfcFailure(context, strength) }
    }
}
