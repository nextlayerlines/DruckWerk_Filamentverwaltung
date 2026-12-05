package de.druckwerk.filament.ui

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import de.druckwerk.filament.R
import de.druckwerk.filament.data.ScanVibration
import de.druckwerk.filament.nfc.NfcSpoolIo
import de.druckwerk.filament.nfc.NfcSpoolTag
import de.druckwerk.filament.nfc.NfcWriteResult
import java.util.concurrent.atomic.AtomicBoolean

private sealed interface WriteState {
    data object Waiting : WriteState
    data object Writing : WriteState
    data class Done(val payload: String) : WriteState
    data class Failed(val message: String) : WriteState
}

/**
 * Dialog zum Beschreiben eines NFC-Tags mit `DruckWerk(ID…)`.
 *
 * Der Tag wird nur beschrieben, nie auf „nur lesbar“ gesetzt.
 */
@Composable
fun NfcWriteDialog(
    spoolId: String,
    onDismiss: () -> Unit,
    vibration: ScanVibration = ScanVibration.MEDIUM,
) {
    var state by remember(spoolId) { mutableStateOf<WriteState>(WriteState.Waiting) }
    val claimed = remember(spoolId) { AtomicBoolean(false) }
    val handler = remember { Handler(Looper.getMainLooper()) }
    val vibrateSuccess = rememberScanVibration(vibration)
    val vibrateFailure = rememberNfcFailureVibration(vibration)

    // Erfolg und Fehler bewusst mit unterschiedlichem Muster: ein Impuls beim
    // erfolgreichen Schreiben, zwei Impulse bei einem Fehler.
    LaunchedEffect(state) {
        when (state) {
            is WriteState.Done -> vibrateSuccess()
            is WriteState.Failed -> vibrateFailure()
            else -> Unit
        }
    }

    // Solange der Dialog offen ist, bleibt der Reader aktiv – auch nach dem
    // Schreiben. So blendet Android die Systemmeldung „NFC-Tag erkannt“ nicht
    // ein, solange der Tag noch am Gerät liegt; [claimed] verhindert, dass
    // derselbe Tag mehrfach verarbeitet wird.
    NfcTagListener(enabled = true) { tag ->
        if (!claimed.compareAndSet(false, true)) return@NfcTagListener
        handler.post { state = WriteState.Writing }
        val result = runCatching { NfcSpoolIo.writeSpoolId(tag, spoolId) }
            .getOrElse {
                NfcWriteResult.Failure(it.message ?: "Tag konnte nicht beschrieben werden.")
            }
        handler.post {
            state = when (result) {
                is NfcWriteResult.Success -> WriteState.Done(NfcSpoolTag.payload(spoolId))
                is NfcWriteResult.Failure -> WriteState.Failed(result.message)
            }
        }
    }

    fun retry() {
        claimed.set(false)
        state = WriteState.Waiting
    }

    Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
        GlassDialogSurface {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (val current = state) {
                    WriteState.Waiting -> {
                        Icon(
                            painter = painterResource(R.drawable.ic_nfc),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "NFC-Tag beschreiben",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Halte den Tag an die NFC-Stelle des Geräts. " +
                                "Der Tag bleibt danach beschreibbar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(14.dp))
                        TagPreview(NfcSpoolTag.payload(spoolId))
                        Spacer(Modifier.height(18.dp))
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                            Text("Abbrechen")
                        }
                    }

                    WriteState.Writing -> {
                        CircularProgressIndicator(modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Tag wird beschrieben …",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Tag bitte ruhig halten.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }

                    is WriteState.Done -> {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Tag beschrieben",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(10.dp))
                        TagPreview(current.payload)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Der Tag bleibt beschreibbar und kann jederzeit neu " +
                                "beschrieben werden.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(18.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = ::retry, modifier = Modifier.weight(1f)) {
                                Text("Erneut")
                            }
                            Button(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                                Text("Fertig")
                            }
                        }
                    }

                    is WriteState.Failed -> {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Schreiben fehlgeschlagen",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = current.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(18.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                                Text("Abbrechen")
                            }
                            Button(onClick = ::retry, modifier = Modifier.weight(1f)) {
                                Text("Erneut")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TagPreview(payload: String) {
    Text(
        text = payload,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center,
    )
}
