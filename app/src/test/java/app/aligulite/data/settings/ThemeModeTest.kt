package app.aligulite.data.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {
    @Test
    fun toggleFlipsBetweenTheTwoModes() {
        assertEquals(ThemeMode.DARK, ThemeMode.LIGHT.toggled())
        assertEquals(ThemeMode.LIGHT, ThemeMode.DARK.toggled())
    }

    @Test
    fun storedValuesRoundTrip() {
        ThemeMode.entries.forEach { assertEquals(it, ThemeMode.fromStored(it.name)) }
    }

    @Test
    fun missingOrUnknownStoredValueFallsBackToDark() {
        assertEquals(ThemeMode.DARK, ThemeMode.fromStored(null))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStored("SYSTEM"))
    }
}
