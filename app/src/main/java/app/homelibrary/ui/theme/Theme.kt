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
    secondary = Clay,
    onSecondary = Color(0xFFF7F3EA),
    background = Paper,
    onBackground = Ink,
    surface = Card,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEFE6D8),
    onSurfaceVariant = Muted,
    outline = Color(0xFFC9BBA8),
    error = Color(0xFF8C3A32),
    onError = Color(0xFFF7F3EA),
)

private val DarkColors = darkColorScheme(
    primary = NightAccent,
    onPrimary = Color(0xFF1C1914),
    primaryContainer = Color(0xFF2F4A42),
    onPrimaryContainer = Color(0xFFD7E6DF),
    secondary = NightClay,
    onSecondary = Color(0xFF1C1914),
    background = NightPaper,
    onBackground = NightInk,
    surface = NightCard,
    onSurface = NightInk,
    surfaceVariant = Color(0xFF332C24),
    onSurfaceVariant = NightMuted,
    outline = Color(0xFF5A5146),
    error = Color(0xFFE0A39A),
    onError = Color(0xFF1C1914),
)

val LocalDarkTheme = compositionLocalOf { false }
val LocalSetDarkTheme = compositionLocalOf<(Boolean) -> Unit> { {} }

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
