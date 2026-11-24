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

/**
 * Natur: warmes Papierweiß mit frischem Grün als Primärfarbe und Terrakotta
 * als Gegenakzent.
 */
private val NatureLight = lightColorScheme(
    primary = Color(0xFF15803D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCFCE7),
    onPrimaryContainer = Color(0xFF052E16),
    secondary = Color(0xFF57534E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7E5E4),
    onSecondaryContainer = Color(0xFF1C1917),
    tertiary = Color(0xFFEA580C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFEDD5),
    onTertiaryContainer = Color(0xFF431407),
    background = Color(0xFFFAF9F6),
    onBackground = Color(0xFF1C1917),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1917),
    surfaceVariant = Color(0xFFF1EFEA),
    onSurfaceVariant = Color(0xFF57534E),
    surfaceTint = Color(0xFF15803D),
    outline = Color(0xFFD6D3D1),
    outlineVariant = Color(0xFFE7E5E4),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE7E3DC),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFDFCFA),
    surfaceContainer = Color(0xFFF3F1EC),
    surfaceContainerHigh = Color(0xFFEDEAE4),
    surfaceContainerHighest = Color(0xFFE7E3DC),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

private val NatureDark = darkColorScheme(
    primary = Color(0xFF4ADE80),
    onPrimary = Color(0xFF052E16),
    primaryContainer = Color(0xFF14532D),
    onPrimaryContainer = Color(0xFFDCFCE7),
    secondary = Color(0xFFA8A29E),
    onSecondary = Color(0xFF1C1917),
    secondaryContainer = Color(0xFF292524),
    onSecondaryContainer = Color(0xFFE7E5E4),
    tertiary = Color(0xFFFB923C),
    onTertiary = Color(0xFF431407),
    tertiaryContainer = Color(0xFF7C2D12),
    onTertiaryContainer = Color(0xFFFFEDD5),
    background = Color(0xFF141210),
    onBackground = Color(0xFFF5F5F4),
    surface = Color(0xFF1F1C19),
    onSurface = Color(0xFFF5F5F4),
    surfaceVariant = Color(0xFF2A2521),
    onSurfaceVariant = Color(0xFFC7C2BC),
    surfaceTint = Color(0xFF4ADE80),
    outline = Color(0xFF57534E),
    outlineVariant = Color(0xFF3A342F),
    surfaceBright = Color(0xFF2A2521),
    surfaceDim = Color(0xFF141210),
    surfaceContainerLowest = Color(0xFF1A1714),
    surfaceContainerLow = Color(0xFF1F1C19),
    surfaceContainer = Color(0xFF262220),
    surfaceContainerHigh = Color(0xFF2C2724),
    surfaceContainerHighest = Color(0xFF332D29),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
)

/**
 * Tech & SaaS: kühle, leicht bläuliche Dashboard-Flächen mit Teal als
 * Primärfarbe und Violett als sekundärem Akzent.
 */
private val TechLight = lightColorScheme(
    primary = Color(0xFF0D9488),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = Color(0xFF64748B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF0D1117),
    tertiary = Color(0xFF7C3AED),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE9FE),
    onTertiaryContainer = Color(0xFF2E1065),
    background = Color(0xFFF4F6FA),
    onBackground = Color(0xFF0D1117),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0D1117),
    surfaceVariant = Color(0xFFEEF2F7),
    onSurfaceVariant = Color(0xFF475569),
    surfaceTint = Color(0xFF0D9488),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE0E8F2),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFBFCFE),
    surfaceContainer = Color(0xFFEEF2F9),
    surfaceContainerHigh = Color(0xFFE7EDF5),
    surfaceContainerHighest = Color(0xFFE0E8F2),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

private val TechDark = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFFA78BFA),
    onTertiary = Color(0xFF2E1065),
    tertiaryContainer = Color(0xFF4C1D95),
    onTertiaryContainer = Color(0xFFEDE9FE),
    background = Color(0xFF090D16),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF131B2E),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1B2438),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceTint = Color(0xFF2DD4BF),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF243049),
    surfaceBright = Color(0xFF1D2840),
    surfaceDim = Color(0xFF090D16),
    surfaceContainerLowest = Color(0xFF0D1320),
    surfaceContainerLow = Color(0xFF131B2E),
    surfaceContainer = Color(0xFF182136),
    surfaceContainerHigh = Color(0xFF1D2840),
    surfaceContainerHighest = Color(0xFF23304A),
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

    ThemeDesign.NATUR -> if (dark) {
        ThemeSwatch(
            background = Color(0xFF141210),
            panel = Color(0xFF1F1C19),
            accent = Color(0xFF4ADE80),
        )
    } else {
        ThemeSwatch(
            background = Color(0xFFFAF9F6),
            panel = Color(0xFFFFFFFF),
            accent = Color(0xFF15803D),
        )
    }

    ThemeDesign.TECH_SAAS -> if (dark) {
        ThemeSwatch(
            background = Color(0xFF090D16),
            panel = Color(0xFF131B2E),
            accent = Color(0xFF2DD4BF),
        )
    } else {
        ThemeSwatch(
            background = Color(0xFFF4F6FA),
            panel = Color(0xFFFFFFFF),
            accent = Color(0xFF0D9488),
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
        ThemeDesign.NATUR -> if (dark) NatureDark else NatureLight
        ThemeDesign.TECH_SAAS -> if (dark) TechDark else TechLight
    }
    MaterialTheme(
        colorScheme = colors,
        content = content,
    )
}
