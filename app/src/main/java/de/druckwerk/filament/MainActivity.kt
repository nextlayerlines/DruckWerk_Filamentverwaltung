package de.druckwerk.filament

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import de.druckwerk.filament.ui.App
import de.druckwerk.filament.ui.theme.DruckWerkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DruckWerkTheme {
                App()
            }
        }
    }
}
