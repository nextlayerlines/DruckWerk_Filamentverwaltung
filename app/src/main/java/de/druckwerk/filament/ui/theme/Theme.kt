package de.druckwerk.filament.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import de.druckwerk.filament.data.ThemeDesign
import de.druckwerk.filament.data.ThemeMode

/**
 * Petrol & Copper – das bisherige Design: petrolfarbene Primärfarbe mit
 * warmen Kupfer-Akzenten.
 */
private val PetrolLight = lightColorScheme(
    primary = Color(0xFF00695C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFA6F2E4),
    onPrimaryContainer = Color(0xFF00201B),
    secondary = Color(0xFF4A635E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCE8E1),
    onSecondaryContainer = Color(0xFF06201B),
    tertiary = Color(0xFF9A4520),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDBCB),
    onTertiaryContainer = Color(0xFF351000),
    background = Color(0xFFFBFDFB),
    onBackground = Color(0xFF191C1B),
    surface = Color(0xFFFBFDFB),
    onSurface = Color(0xFF191C1B),
    surfaceVariant = Color(0xFFDBE5E1),
    onSurfaceVariant = Color(0xFF3F4946),
    outline = Color(0xFF6F7976),
    surfaceContainer = Color(0xFFE4ECE8),
)

private val PetrolDark = darkColorScheme(
    primary = Color(0xFF89D6C9),
    onPrimary = Color(0xFF003731),
    primaryContainer = Color(0xFF005048),
    onPrimaryContainer = Color(0xFFA6F2E4),
    secondary = Color(0xFFB1CCC5),
    onSecondary = Color(0xFF1C3530),
    secondaryContainer = Color(0xFF334B46),
    onSecondaryContainer = Color(0xFFCCE8E1),
    tertiary = Color(0xFFFFB597),
    onTertiary = Color(0xFF552006),
    tertiaryContainer = Color(0xFF77320F),
    onTertiaryContainer = Color(0xFFFFDBCB),
    background = Color(0xFF101412),
    onBackground = Color(0xFFE0E3E1),
    surface = Color(0xFF101412),
    onSurface = Color(0xFFE0E3E1),
    surfaceVariant = Color(0xFF3F4946),
    onSurfaceVariant = Color(0xFFBEC9C5),
    outline = Color(0xFF89938F),
    surfaceContainer = Color(0xFF323A37),
)

/**
 * Clean Slate & Indigo: Slate-Flächen mit Indigo-Akzent. Tiefe entsteht im
 * Hellmodus über Schatten, im Dunkelmodus über hellere Kartenabstufungen –
 * reines Schwarz kommt nicht vor.
 */
private val SlateLight = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = Color(0xFF64748B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = Color(0xFF7C3AED),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE9FE),
    onTertiaryContainer = Color(0xFF2E1065),
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),
    surfaceTint = Color(0xFF4F46E5),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE2E8F0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFBFCFE),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFEDF2F7),
    surfaceContainerHighest = Color(0xFFE7EDF4),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

private val SlateDark = darkColorScheme(
    primary = Color(0xFF818CF8),
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF312E81),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF283548),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFFC4B5FD),
    onTertiary = Color(0xFF2E1065),
    tertiaryContainer = Color(0xFF4C1D95),
    onTertiaryContainer = Color(0xFFEDE9FE),
    background = Color(0xFF0B0F19),
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF111827),
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceTint = Color(0xFF818CF8),
    outline = Color(0xFF3B4A63),
    outlineVariant = Color(0xFF283548),
    surfaceBright = Color(0xFF1E293B),
    surfaceDim = Color(0xFF0B0F19),
    surfaceContainerLowest = Color(0xFF111827),
    surfaceContainerLow = Color(0xFF111827),
    surfaceContainer = Color(0xFF1E293B),
    surfaceContainerHigh = Color(0xFF243147),
    surfaceContainerHighest = Color(0xFF283548),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
)

/** Leitfarben eines Designs, z. B. für die Vorschau in den Einstellungen. */
data class ThemeSwatch(
    val background: Color,
    val panel: Color,
    val accent: Color,
)

/** Drei Vorschaufarben des Designs im hellen oder dunklen Modus. */
fun themeSwatch(design: ThemeDesign, dark: Boolean): ThemeSwatch = when (design) {
    ThemeDesign.PETROL_COPPER -> if (dark) {
        ThemeSwatch(
            background = Color(0xFF101412),
            panel = Color(0xFF3F4946),
            accent = Color(0xFF89D6C9),
        )
    } else {
        ThemeSwatch(
            background = Color(0xFFFBFDFB),
            panel = Color(0xFFDBE5E1),
            accent = Color(0xFF00695C),
        )
    }

    ThemeDesign.CLEAN_SLATE_INDIGO -> if (dark) {
        ThemeSwatch(
            background = Color(0xFF0B0F19),
            panel = Color(0xFF1E293B),
            accent = Color(0xFF818CF8),
        )
    } else {
        ThemeSwatch(
            background = Color(0xFFF8FAFC),
            panel = Color(0xFFF1F5F9),
            accent = Color(0xFF4F46E5),
        )
    }
}

@Composable
fun DruckWerkTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themeDesign: ThemeDesign = ThemeDesign.PETROL_COPPER,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colors = when (themeDesign) {
        ThemeDesign.PETROL_COPPER -> if (dark) PetrolDark else PetrolLight
        ThemeDesign.CLEAN_SLATE_INDIGO -> if (dark) SlateDark else SlateLight
    }
    MaterialTheme(
        colorScheme = colors,
        content = content,
    )
}
