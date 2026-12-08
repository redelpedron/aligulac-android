package app.aligulite.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import app.aligulite.data.settings.ThemeMode

/** Colours Material 3 has no role for. */
@Immutable
data class GruvboxExtras(
    val win: Color,
    val loss: Color,
    val neutral: Color,
    /** Tile behind race badges; Aligulac's icons are drawn for light backgrounds. */
    val raceBadgeTile: Color,
)

// Every text/background pair below is checked for WCAG AA (4.5:1) in GruvboxContrastTest.
// Light mode uses faded orange as primary: faded yellow only reaches 3.3:1 on the cream background.

internal val DarkColors: ColorScheme = darkColorScheme(
    primary = Gruvbox.BrightYellow,
    onPrimary = Gruvbox.Dark0,
    primaryContainer = Gruvbox.Dark2,
    onPrimaryContainer = Gruvbox.BrightYellow,
    inversePrimary = Gruvbox.FadedYellow,
    secondary = Gruvbox.BrightAqua,
    onSecondary = Gruvbox.Dark0,
    secondaryContainer = Gruvbox.Dark1,
    onSecondaryContainer = Gruvbox.BrightAqua,
    tertiary = Gruvbox.BrightBlue,
    onTertiary = Gruvbox.Dark0,
    tertiaryContainer = Gruvbox.Dark1,
    onTertiaryContainer = Gruvbox.Light1,
    background = Gruvbox.Dark0,
    onBackground = Gruvbox.Light1,
    surface = Gruvbox.Dark0,
    onSurface = Gruvbox.Light1,
    surfaceVariant = Gruvbox.Dark1,
    onSurfaceVariant = Gruvbox.Light2,
    surfaceTint = Gruvbox.BrightYellow,
    inverseSurface = Gruvbox.Light1,
    inverseOnSurface = Gruvbox.Dark0,
    error = Gruvbox.BrightRed,
    onError = Gruvbox.Dark0Hard,
    errorContainer = Gruvbox.Dark1,
    onErrorContainer = Gruvbox.Light1,
    outline = Gruvbox.Gray,
    outlineVariant = Gruvbox.Dark2,
    scrim = Color.Black,
    surfaceBright = Gruvbox.Dark2,
    surfaceDim = Gruvbox.Dark0Hard,
    surfaceContainerLowest = Gruvbox.Dark0Hard,
    surfaceContainerLow = Gruvbox.Dark0,
    surfaceContainer = Gruvbox.Dark0Soft,
    surfaceContainerHigh = Gruvbox.Dark1,
    surfaceContainerHighest = Gruvbox.Dark2,
)

internal val LightColors: ColorScheme = lightColorScheme(
    primary = Gruvbox.FadedOrange,
    onPrimary = Gruvbox.Light0,
    primaryContainer = Gruvbox.Light1,
    onPrimaryContainer = Gruvbox.Dark1,
    inversePrimary = Gruvbox.BrightYellow,
    secondary = Gruvbox.FadedBlue,
    onSecondary = Gruvbox.Light0,
    secondaryContainer = Gruvbox.Light1,
    onSecondaryContainer = Gruvbox.FadedBlue,
    tertiary = Gruvbox.FadedPurple,
    onTertiary = Gruvbox.Light0,
    tertiaryContainer = Gruvbox.Light1,
    onTertiaryContainer = Gruvbox.Dark1,
    background = Gruvbox.Light0,
    onBackground = Gruvbox.Dark1,
    surface = Gruvbox.Light0,
    onSurface = Gruvbox.Dark1,
    surfaceVariant = Gruvbox.Light1,
    onSurfaceVariant = Gruvbox.Dark2,
    surfaceTint = Gruvbox.FadedOrange,
    inverseSurface = Gruvbox.Dark1,
    inverseOnSurface = Gruvbox.Light0,
    error = Gruvbox.FadedRed,
    onError = Gruvbox.Light0,
    errorContainer = Gruvbox.Light1,
    onErrorContainer = Gruvbox.FadedRed,
    outline = Gruvbox.Gray,
    outlineVariant = Gruvbox.Light2,
    scrim = Color.Black,
    surfaceBright = Gruvbox.Light0Hard,
    surfaceDim = Gruvbox.Light1,
    surfaceContainerLowest = Gruvbox.Light0Hard,
    surfaceContainerLow = Gruvbox.Light0,
    surfaceContainer = Gruvbox.Light0Soft,
    surfaceContainerHigh = Gruvbox.Light1,
    surfaceContainerHighest = Gruvbox.Light2,
)

internal val DarkExtras = GruvboxExtras(
    win = Gruvbox.BrightGreen,
    loss = Gruvbox.BrightRed,
    neutral = Gruvbox.Gray,
    raceBadgeTile = Gruvbox.Light1,
)

internal val LightExtras = GruvboxExtras(
    win = Gruvbox.FadedGreen,
    loss = Gruvbox.FadedRed,
    neutral = Gruvbox.Gray,
    raceBadgeTile = Color.Transparent,
)

private val LocalGruvboxExtras = staticCompositionLocalOf { DarkExtras }

/** Dynamic colour is never used; [mode] alone decides light or dark. */
@Composable
fun AligulacAndroidTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = mode == ThemeMode.DARK
    CompositionLocalProvider(LocalGruvboxExtras provides if (dark) DarkExtras else LightExtras) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            content = content,
        )
    }
}

object AligulacAndroidTheme {
    val extras: GruvboxExtras
        @Composable @ReadOnlyComposable
        get() = LocalGruvboxExtras.current
}
