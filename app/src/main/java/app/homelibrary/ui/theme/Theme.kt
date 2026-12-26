package app.homelibrary.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

private val Paper = Color(0xFFF4EFE6)
private val Ink = Color(0xFF2B261F)
private val Accent = Color(0xFF2F5D50)
private val Card = Color(0xFFFFFAF3)
private val Muted = Color(0xFF6D6458)
private val Clay = Color(0xFF8A5A3B)

private val NightPaper = Color(0xFF1C1914)
private val NightInk = Color(0xFFEDE4D6)
private val NightAccent = Color(0xFF8FBFB0)
private val NightCard = Color(0xFF262119)
private val NightMuted = Color(0xFFB5AA9A)
private val NightClay = Color(0xFFC4A484)

private val LightColors = lightColorScheme(
    primary = Accent,
    onPrimary = Color(0xFFF7F3EA),
    primaryContainer = Color(0xFFD7E6DF),
    onPrimaryContainer = Color(0xFF1C3B33),
    inversePrimary = Color(0xFF8FBFB0),
    secondary = Clay,
    onSecondary = Color(0xFFF7F3EA),
    secondaryContainer = Color(0xFFE8D5C4),
    onSecondaryContainer = Color(0xFF3D2A1C),
    tertiary = Color(0xFF5C6B4A),
    onTertiary = Color(0xFFF7F3EA),
    tertiaryContainer = Color(0xFFDCE4D2),
    onTertiaryContainer = Color(0xFF24301C),
    background = Paper,
    onBackground = Ink,
    surface = Card,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEFE6D8),
    onSurfaceVariant = Muted,
    surfaceTint = Accent,
    inverseSurface = Ink,
    inverseOnSurface = Paper,
    error = Color(0xFF8C3A32),
    onError = Color(0xFFF7F3EA),
    errorContainer = Color(0xFFF0D4CF),
    onErrorContainer = Color(0xFF3F1713),
    outline = Color(0xFFC9BBA8),
    outlineVariant = Color(0xFFD9CBB8),
    scrim = Color(0xFF2B261F),
)

private val DarkColors = darkColorScheme(
    primary = NightAccent,
    onPrimary = Color(0xFF1C1914),
    primaryContainer = Color(0xFF2F4A42),
    onPrimaryContainer = Color(0xFFD7E6DF),
    inversePrimary = Accent,
    secondary = NightClay,
    onSecondary = Color(0xFF1C1914),
    secondaryContainer = Color(0xFF4A382C),
    onSecondaryContainer = Color(0xFFE8D5C4),
    tertiary = Color(0xFFB7C4A6),
    onTertiary = Color(0xFF1C1914),
    tertiaryContainer = Color(0xFF3A4432),
    onTertiaryContainer = Color(0xFFDCE4D2),
    background = NightPaper,
    onBackground = NightInk,
    surface = NightCard,
    onSurface = NightInk,
    surfaceVariant = Color(0xFF332C24),
    onSurfaceVariant = NightMuted,
    surfaceTint = NightAccent,
    inverseSurface = NightInk,
    inverseOnSurface = NightPaper,
    error = Color(0xFFE0A39A),
    onError = Color(0xFF1C1914),
    errorContainer = Color(0xFF5A2C28),
    onErrorContainer = Color(0xFFF0D4CF),
    outline = Color(0xFF5A5146),
    outlineVariant = Color(0xFF433C34),
    scrim = Color(0xFF0E0C0A),
)

val LocalDarkTheme = compositionLocalOf { false }
val LocalSetDarkTheme = compositionLocalOf<(Boolean) -> Unit> { {} }

/** Применяет цветовую схему и типографику приложения. */
@Composable
fun HomeLibraryTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = HomeLibraryTypography,
        content = content,
    )
}
