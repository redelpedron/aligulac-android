package app.aligulacandroid.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {
    @Test
    fun nextCyclesLightDarkOledAndBackToLight() {
        assertEquals(ThemeMode.DARK, ThemeMode.LIGHT.next())
        assertEquals(ThemeMode.OLED, ThemeMode.DARK.next())
        assertEquals(ThemeMode.LIGHT, ThemeMode.OLED.next())
    }

    @Test
    fun onlyLightIsNotDark() {
        assertFalse(ThemeMode.LIGHT.isDark)
        assertTrue(ThemeMode.DARK.isDark)
        assertTrue(ThemeMode.OLED.isDark)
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
