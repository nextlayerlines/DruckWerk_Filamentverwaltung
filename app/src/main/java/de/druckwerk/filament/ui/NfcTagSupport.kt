package de.druckwerk.filament.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import de.druckwerk.filament.nfc.NfcSpoolIo

/** Wahr, wenn das Gerät NFC-Hardware hat (auch wenn NFC ausgeschaltet ist). */
fun nfcSupported(context: Context): Boolean = NfcAdapter.getDefaultAdapter(context) != null

/** Wahr, wenn NFC-Hardware vorhanden, aber am Gerät ausgeschaltet ist. */
fun nfcTurnedOff(context: Context): Boolean =
    NfcAdapter.getDefaultAdapter(context)?.isEnabled == false

/**
 * Meldet aufgelegte NFC-Tags, solange [enabled] gilt.
 *
 * [onTag] läuft auf dem Reader-Thread und darf dort blockieren (Lesen/
 * Schreiben). Ergebnisse für die Oberfläche müssen auf den Main-Thread
 * gegeben werden.
 */
@Composable
fun NfcTagListener(
    enabled: Boolean,
    onTag: (Tag) -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val currentOnTag by rememberUpdatedState(onTag)

    DisposableEffect(enabled, activity) {
        val adapter = NfcAdapter.getDefaultAdapter(context)
        if (!enabled || adapter == null || activity == null) {
            onDispose { }
        } else {
            val flags = NfcAdapter.FLAG_READER_NFC_A or
                NfcAdapter.FLAG_READER_NFC_B or
                NfcAdapter.FLAG_READER_NFC_F or
                NfcAdapter.FLAG_READER_NFC_V or
                NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS
            val callback = NfcAdapter.ReaderCallback { tag -> currentOnTag(tag) }
            runCatching {
                adapter.enableReaderMode(activity, callback, flags, null)
            }
            onDispose {
                runCatching { adapter.disableReaderMode(activity) }
            }
        }
    }
}

/** Liest Spool-IDs von aufgelegten Tags und meldet sie auf dem Main-Thread. */
@Composable
fun NfcTagReader(
    enabled: Boolean,
    onId: (String) -> Unit,
) {
    val handler = remember { Handler(Looper.getMainLooper()) }
    val currentOnId by rememberUpdatedState(onId)
    NfcTagListener(enabled) { tag ->
        val id = runCatching { NfcSpoolIo.readSpoolId(tag) }.getOrNull()
        if (id != null) handler.post { currentOnId(id) }
    }
}

/** Nächstgelegene Activity zu einem (ggf. umhüllten) Context. */
internal fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}
