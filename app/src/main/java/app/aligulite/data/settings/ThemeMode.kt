package app.aligulite.data.settings

/** The app's own light/dark choice. The system dark-mode setting is deliberately ignored. */
enum class ThemeMode {
    LIGHT,
    DARK;

    fun toggled(): ThemeMode = if (this == LIGHT) DARK else LIGHT

    companion object {
        val Default = DARK

        /** Unknown or missing stored values fall back to [Default] rather than crashing. */
        fun fromStored(value: String?): ThemeMode = entries.firstOrNull { it.name == value } ?: Default
    }
}
