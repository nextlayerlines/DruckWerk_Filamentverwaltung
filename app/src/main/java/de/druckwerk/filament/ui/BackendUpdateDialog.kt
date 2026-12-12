package de.druckwerk.filament.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import de.druckwerk.filament.data.BackendVersionStatus

/**
 * Weist auf ein zu altes Apps-Script-Backend hin und erklärt, wie die neue
 * Web-App-Version bereitgestellt wird. Die Prüfung läuft beim Start für die
 * aktive, schreibbare Tabelle.
 */
@Composable
fun BackendUpdateDialog(
    issue: BackendVersionStatus,
    onDismiss: () -> Unit,
    onOpenTables: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        GlassDialogSurface {
            Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Backend veraltet",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Für „${issue.profileName}“ meldet das Apps-Script " +
                        "Backend-Version ${issue.foundLabel}. Diese App benötigt " +
                        "mindestens ${issue.required}.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Bitte in Apps Script den Code aus apps-script/Code.gs " +
                        "einfügen und unter „Bereitstellen → Bereitstellungen " +
                        "verwalten → Bearbeiten → Neue Version“ bereitstellen. " +
                        "Danach den Verbindungstest erneut ausführen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(18.dp))
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Verstanden")
                }
                TextButton(onClick = onOpenTables, modifier = Modifier.fillMaxWidth()) {
                    Text("Zu den Tabellen")
                }
            }
        }
    }
}
