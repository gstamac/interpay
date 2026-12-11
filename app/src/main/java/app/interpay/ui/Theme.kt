package app.interpay.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** The EU flag's official colours: "Reflex Blue" and the yellow of the stars. */
object EuColors {
    val Blue = Color(0xFF003399)
    val Yellow = Color(0xFFFFCC00)
}

/**
 * EU blue for actions and accents, EU yellow for small highlights only. Yellow never carries white text and is never
 * used for text on a light background, because neither would be readable.
 *
 * Every surface colour is set, so nothing falls back to Material's default purple-tinted palette. Dynamic colour
 * (the wallpaper-based palette of Android 12+) is deliberately not used, so the app looks the same on every phone.
 */
private val LightColors = lightColorScheme(
    primary = EuColors.Blue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE1FF),
    onPrimaryContainer = Color(0xFF00154F),
    inversePrimary = Color(0xFFB5C4FF),
    secondary = EuColors.Yellow,
    onSecondary = Color(0xFF221B00),
    secondaryContainer = Color(0xFFFFE17A),
    onSecondaryContainer = Color(0xFF221B00),
    tertiary = Color(0xFF4F5B7A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD8E2FF),
    onTertiaryContainer = Color(0xFF0B1833),
    background = Color(0xFFFAFAFF),
    onBackground = Color(0xFF1A1B21),
    surface = Color(0xFFFAFAFF),
    onSurface = Color(0xFF1A1B21),
    surfaceVariant = Color(0xFFE1E2EE),
    onSurfaceVariant = Color(0xFF44464F),
    surfaceTint = EuColors.Blue,
    inverseSurface = Color(0xFF2F3036),
    inverseOnSurface = Color(0xFFF1F0F7),
    outline = Color(0xFF757780),
    outlineVariant = Color(0xFFC5C6D2),
    surfaceBright = Color(0xFFFAFAFF),
    surfaceDim = Color(0xFFDADAE2),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF4F4FC),
    surfaceContainer = Color(0xFFEEEEF6),
    surfaceContainerHigh = Color(0xFFE8E8F0),
    surfaceContainerHighest = Color(0xFFE2E2EA),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB5C4FF),
    onPrimary = Color(0xFF00267F),
    primaryContainer = Color(0xFF0B3BA8),
    onPrimaryContainer = Color(0xFFDCE1FF),
    inversePrimary = EuColors.Blue,
    secondary = EuColors.Yellow,
    onSecondary = Color(0xFF3A3000),
    secondaryContainer = Color(0xFF544600),
    onSecondaryContainer = Color(0xFFFFE17A),
    tertiary = Color(0xFFB8C6EA),
    onTertiary = Color(0xFF223050),
    tertiaryContainer = Color(0xFF394668),
    onTertiaryContainer = Color(0xFFD8E2FF),
    background = Color(0xFF111319),
    onBackground = Color(0xFFE2E2EA),
    surface = Color(0xFF111319),
    onSurface = Color(0xFFE2E2EA),
    surfaceVariant = Color(0xFF44464F),
    onSurfaceVariant = Color(0xFFC5C6D2),
    surfaceTint = Color(0xFFB5C4FF),
    inverseSurface = Color(0xFFE2E2EA),
    inverseOnSurface = Color(0xFF2F3036),
    outline = Color(0xFF8F909A),
    outlineVariant = Color(0xFF44464F),
    surfaceBright = Color(0xFF373940),
    surfaceDim = Color(0xFF111319),
    surfaceContainerLowest = Color(0xFF0C0E14),
    surfaceContainerLow = Color(0xFF1A1B21),
    surfaceContainer = Color(0xFF1E1F26),
    surfaceContainerHigh = Color(0xFF282A30),
    surfaceContainerHighest = Color(0xFF33353B),
)

@Composable
fun InterPayTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors, content = content)
}
