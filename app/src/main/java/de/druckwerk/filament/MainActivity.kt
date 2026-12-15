package de.druckwerk.filament

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.nfc.NdefMessage
import android.nfc.NfcAdapter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import de.druckwerk.filament.data.SettingsStore
import de.druckwerk.filament.data.UiTextScale
import de.druckwerk.filament.nfc.NfcSpoolIo
import de.druckwerk.filament.ui.App
import de.druckwerk.filament.ui.ProvideDialogSystemInsets
import de.druckwerk.filament.ui.theme.DruckWerkTheme

/** Aktionen der App-Verknüpfungen, siehe res/xml/shortcuts.xml. */
const val ACTION_NEW_SPOOL = "de.druckwerk.filament.action.NEW_SPOOL"
const val ACTION_SCAN = "de.druckwerk.filament.action.SCAN"

class MainActivity : ComponentActivity() {

    /** Aktion, mit der die App gestartet wurde – bestimmt das Startziel. */
    private var initialAction: String? = null
    /** NFC-Spool-ID, mit der die App gestartet wurde. */
    private var initialNfcId: String? = null
    /** Aktion, die eintrifft, während die App schon läuft. */
    private var pendingAction by mutableStateOf<String?>(null)
    /** NFC-Spool-ID, die eintrifft, während die App schon läuft. */
    private var pendingNfcId by mutableStateOf<String?>(null)
    /** Schriftgröße, mit der diese Activity erzeugt wurde. */
    private var appliedTextScalePercent = UiTextScale.DEFAULT_PERCENT

    /**
     * Wendet die App-Schriftgröße auf die Ressourcen dieser Activity an.
     * Dadurch skalieren auch Menüs, Dialoge und andere eigene Fenster, die
     * ihre Größe aus der Activity-Konfiguration beziehen (eine reine
     * Compose-Dichte würde dort nicht greifen).
     */
    override fun attachBaseContext(newBase: Context) {
        val percent = SettingsStore(newBase).uiTextScalePercent
        appliedTextScalePercent = percent
        val config = Configuration(newBase.resources.configuration)
        config.fontScale *= UiTextScale.scale(percent)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        initialAction = shortcutAction(intent)
        initialNfcId = nfcSpoolId(intent)
        setContent {
            val context = LocalContext.current
            val settings = remember { SettingsStore(context) }
            var themeMode by remember { mutableStateOf(settings.themeMode) }
            var themeDesign by remember { mutableStateOf(settings.themeDesign) }
            var textScalePercent by remember { mutableStateOf(settings.uiTextScalePercent) }

            DruckWerkTheme(
                themeMode = themeMode,
                themeDesign = themeDesign,
            ) {
                ProvideDialogSystemInsets {
                    App(
                        themeMode = themeMode,
                        themeDesign = themeDesign,
                        onThemeModeChange = { mode ->
                            settings.themeMode = mode
                            themeMode = mode
                        },
                        onThemeDesignChange = { design ->
                            settings.themeDesign = design
                            themeDesign = design
                        },
                        uiTextScalePercent = textScalePercent,
                        onUiTextScaleChange = { percent ->
                            settings.uiTextScalePercent = percent
                            val next = settings.uiTextScalePercent
                            textScalePercent = next
                            // Die Schriftgröße steckt in der Activity-Konfiguration;
                            // damit sie überall greift, die Activity neu aufbauen.
                            if (next != appliedTextScalePercent) recreate()
                        },
                        initialAction = initialAction,
                        pendingAction = pendingAction,
                        onActionHandled = { pendingAction = null },
                        initialNfcId = initialNfcId,
                        pendingNfcId = pendingNfcId,
                        onNfcHandled = { pendingNfcId = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingAction = shortcutAction(intent)
        pendingNfcId = nfcSpoolId(intent)
    }

    private fun shortcutAction(intent: Intent?): String? = when (intent?.action) {
        ACTION_NEW_SPOOL -> ACTION_NEW_SPOOL
        ACTION_SCAN -> ACTION_SCAN
        else -> null
    }

    @Suppress("DEPRECATION")
    private fun nfcSpoolId(intent: Intent?): String? {
        if (intent?.action != NfcAdapter.ACTION_NDEF_DISCOVERED) return null
        val messages = intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)
            ?: return null
        val message = messages.firstOrNull() as? NdefMessage ?: return null
        return NfcSpoolIo.spoolIdFrom(message)
    }
}
