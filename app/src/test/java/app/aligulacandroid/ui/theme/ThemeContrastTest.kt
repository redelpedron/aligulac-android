package app.aligulacandroid.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG 2.x contrast checks so a palette tweak can't quietly make text unreadable. */
class ThemeContrastTest {

    @Test
    fun lightSchemeTextMeetsAA() = assertTextPairs("light", LightColors)

    @Test
    fun darkSchemeTextMeetsAA() = assertTextPairs("dark", DarkColors)

    @Test
    fun oledSchemeTextMeetsAA() = assertTextPairs("oled", OledColors)

    @Test
    fun oledSurfacesAreTrueBlack() {
        assertEquals(Color.Black, OledColors.background)
        assertEquals(Color.Black, OledColors.surface)
    }

    @Test
    fun winLossColoursAreDistinguishableOnSurface() {
        // Deltas always carry a +/− sign too, so the 3:1 non-text threshold applies.
        listOf(
            "light" to (LightColors to LightExtras),
            "dark" to (DarkColors to DarkExtras),
            "oled" to (OledColors to OledExtras),
        )
            .forEach { (name, pair) ->
                val (scheme, extras) = pair
                assertAtLeast("$name win", extras.win, scheme.surface, 3.0)
                assertAtLeast("$name loss", extras.loss, scheme.surface, 3.0)
            }
    }

    private fun assertTextPairs(name: String, s: ColorScheme) {
        val pairs = mutableListOf(
            "primary" to (s.onPrimary to s.primary),
            "primaryContainer" to (s.onPrimaryContainer to s.primaryContainer),
            "secondary" to (s.onSecondary to s.secondary),
            "secondaryContainer" to (s.onSecondaryContainer to s.secondaryContainer),
            "tertiary" to (s.onTertiary to s.tertiary),
            "tertiaryContainer" to (s.onTertiaryContainer to s.tertiaryContainer),
            "error" to (s.onError to s.error),
            "errorContainer" to (s.onErrorContainer to s.errorContainer),
            "background" to (s.onBackground to s.background),
            "surface" to (s.onSurface to s.surface),
            "surfaceVariant" to (s.onSurfaceVariant to s.surfaceVariant),
            "inverseSurface" to (s.inverseOnSurface to s.inverseSurface),
            "primary text on surface" to (s.primary to s.surface),
        )
        listOf(
            "surfaceContainerLowest" to s.surfaceContainerLowest,
            "surfaceContainerLow" to s.surfaceContainerLow,
            "surfaceContainer" to s.surfaceContainer,
            "surfaceContainerHigh" to s.surfaceContainerHigh,
            "surfaceContainerHighest" to s.surfaceContainerHighest,
        ).forEach { (label, bg) ->
            pairs += "onSurface on $label" to (s.onSurface to bg)
            pairs += "onSurfaceVariant on $label" to (s.onSurfaceVariant to bg)
        }
        pairs.forEach { (label, pair) -> assertAtLeast("$name $label", pair.first, pair.second, 4.5) }
    }

    private fun assertAtLeast(label: String, fg: Color, bg: Color, minimum: Double) {
        val ratio = contrast(fg, bg)
        assertTrue("$label contrast %.2f < %.1f".format(ratio, minimum), ratio >= minimum)
    }

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun luminance(c: Color): Double {
        fun channel(v: Float): Double {
            val x = v.toDouble()
            return if (x <= 0.03928) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    }
}
