package de.druckwerk.filament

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
import de.druckwerk.filament.ui.App
import de.druckwerk.filament.ui.theme.DruckWerkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val settings = remember { SettingsStore(context) }
            var themeMode by remember { mutableStateOf(settings.themeMode) }

            DruckWerkTheme(themeMode = themeMode) {
                App(
                    themeMode = themeMode,
                    onThemeModeChange = { mode ->
                        settings.themeMode = mode
                        themeMode = mode
                    },
                )
            }
        }
    }
}
