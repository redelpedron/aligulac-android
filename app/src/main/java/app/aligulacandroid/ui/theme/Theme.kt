package app.aligulacandroid.ui.theme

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
import app.aligulacandroid.data.settings.ThemeMode

/** Colours Material 3 has no role for. */
@Immutable
data class ThemeExtras(
    val win: Color,
    val loss: Color,
    val neutral: Color,
    /** Tile behind race badges; Aligulac's icons are drawn for light backgrounds. */
    val raceBadgeTile: Color,
)

// Plain Material 3 (blue) palettes, written out in full. Every text/background pair below is
// checked for WCAG AA (4.5:1) in ThemeContrastTest.
// OLED is Dark with true black surfaces: the containers step up from black so cards stay visible.

internal val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF0061A4),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD1E4FF),
    onPrimaryContainer = Color(0xFF001D36),
    inversePrimary = Color(0xFF9ECAFF),
    secondary = Color(0xFF535F70),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD7E3F8),
    onSecondaryContainer = Color(0xFF101C2B),
    tertiary = Color(0xFF6B5778),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF2DAFF),
    onTertiaryContainer = Color(0xFF251431),
    background = Color(0xFFFDFCFF),
    onBackground = Color(0xFF1A1C1E),
    surface = Color(0xFFFDFCFF),
    onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFDFE2EB),
    onSurfaceVariant = Color(0xFF43474E),
    surfaceTint = Color(0xFF0061A4),
    inverseSurface = Color(0xFF2F3033),
    inverseOnSurface = Color(0xFFF1F0F4),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF73777F),
    outlineVariant = Color(0xFFC3C7CF),
    scrim = Color.Black,
    surfaceBright = Color(0xFFFDFCFF),
    surfaceDim = Color(0xFFDBDCE0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F3F7),
    surfaceContainer = Color(0xFFEDEDF1),
    surfaceContainerHigh = Color(0xFFE7E8EC),
    surfaceContainerHighest = Color(0xFFE2E2E6),
)

internal val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF9ECAFF),
    onPrimary = Color(0xFF003258),
    primaryContainer = Color(0xFF00497D),
    onPrimaryContainer = Color(0xFFD1E4FF),
    inversePrimary = Color(0xFF0061A4),
    secondary = Color(0xFFBBC7DB),
    onSecondary = Color(0xFF253140),
    secondaryContainer = Color(0xFF3B4858),
    onSecondaryContainer = Color(0xFFD7E3F8),
    tertiary = Color(0xFFD6BEE4),
    onTertiary = Color(0xFF3B2948),
    tertiaryContainer = Color(0xFF523F5F),
    onTertiaryContainer = Color(0xFFF2DAFF),
    background = Color(0xFF1A1C1E),
    onBackground = Color(0xFFE3E2E6),
    surface = Color(0xFF1A1C1E),
    onSurface = Color(0xFFE3E2E6),
    surfaceVariant = Color(0xFF43474E),
    onSurfaceVariant = Color(0xFFC3C7CF),
    surfaceTint = Color(0xFF9ECAFF),
    inverseSurface = Color(0xFFE3E2E6),
    inverseOnSurface = Color(0xFF2F3033),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF8D9199),
    outlineVariant = Color(0xFF43474E),
    scrim = Color.Black,
    surfaceBright = Color(0xFF38393D),
    surfaceDim = Color(0xFF121316),
    surfaceContainerLowest = Color(0xFF0C0E11),
    surfaceContainerLow = Color(0xFF1A1C1E),
    surfaceContainer = Color(0xFF1E2022),
    surfaceContainerHigh = Color(0xFF282A2D),
    surfaceContainerHighest = Color(0xFF333538),
)

internal val OledColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF9ECAFF),
    onPrimary = Color(0xFF003258),
    primaryContainer = Color(0xFF00497D),
    onPrimaryContainer = Color(0xFFD1E4FF),
    inversePrimary = Color(0xFF0061A4),
    secondary = Color(0xFFBBC7DB),
    onSecondary = Color(0xFF253140),
    secondaryContainer = Color(0xFF3B4858),
    onSecondaryContainer = Color(0xFFD7E3F8),
    tertiary = Color(0xFFD6BEE4),
    onTertiary = Color(0xFF3B2948),
    tertiaryContainer = Color(0xFF523F5F),
    onTertiaryContainer = Color(0xFFF2DAFF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFE3E2E6),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFE3E2E6),
    surfaceVariant = Color(0xFF1F2124),
    onSurfaceVariant = Color(0xFFC3C7CF),
    surfaceTint = Color(0xFF9ECAFF),
    inverseSurface = Color(0xFFE3E2E6),
    inverseOnSurface = Color(0xFF2F3033),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF8D9199),
    outlineVariant = Color(0xFF43474E),
    scrim = Color.Black,
    surfaceBright = Color(0xFF2E3033),
    surfaceDim = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0B0C0E),
    surfaceContainer = Color(0xFF121315),
    surfaceContainerHigh = Color(0xFF1A1C1E),
    surfaceContainerHighest = Color(0xFF25272A),
)

internal val LightExtras = ThemeExtras(
    win = Color(0xFF2E7D32),
    loss = Color(0xFFBA1A1A),
    neutral = Color(0xFF73777F),
    raceBadgeTile = Color.Transparent,
)

internal val DarkExtras = ThemeExtras(
    win = Color(0xFF81C784),
    loss = Color(0xFFFFB4AB),
    neutral = Color(0xFF8D9199),
    raceBadgeTile = Color(0xFFE3E2E6),
)

// Accents are the same as Dark's; only the surfaces differ.
internal val OledExtras = DarkExtras

private val LocalThemeExtras = staticCompositionLocalOf { DarkExtras }

/** Dynamic colour is never used; [mode] alone picks the palette. */
@Composable
fun AligulacAndroidTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val colors = when (mode) {
        ThemeMode.LIGHT -> LightColors
        ThemeMode.DARK -> DarkColors
        ThemeMode.OLED -> OledColors
    }
    val extras = when (mode) {
        ThemeMode.LIGHT -> LightExtras
        ThemeMode.DARK -> DarkExtras
        ThemeMode.OLED -> OledExtras
    }
    CompositionLocalProvider(LocalThemeExtras provides extras) {
        MaterialTheme(
            colorScheme = colors,
            content = content,
        )
    }
}

object AligulacAndroidTheme {
    val extras: ThemeExtras
        @Composable @ReadOnlyComposable
        get() = LocalThemeExtras.current
}
