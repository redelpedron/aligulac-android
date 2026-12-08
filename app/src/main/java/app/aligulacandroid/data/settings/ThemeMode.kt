package app.aligulacandroid.data.settings

/**
 * The app's own theme choice. The system dark-mode setting is deliberately ignored.
 * OLED is Dark on true black, which lets OLED panels switch those pixels off.
 */
enum class ThemeMode {
    LIGHT,
    DARK,
    OLED;

    /** Dark and OLED both want light-coloured system-bar icons. */
    val isDark: Boolean get() = this != LIGHT

    /** The theme button cycles Light, Dark, OLED and back to Light. */
    fun next(): ThemeMode = entries[(ordinal + 1) % entries.size]

    companion object {
        val Default = DARK

        /** Unknown or missing stored values fall back to [Default] rather than crashing. */
        fun fromStored(value: String?): ThemeMode = entries.firstOrNull { it.name == value } ?: Default
    }
}
