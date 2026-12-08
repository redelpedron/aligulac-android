package app.aligulacandroid.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.aligulacandroid.R
import app.aligulacandroid.data.settings.ThemeMode

/** Shows the mode you would switch *to*: a moon while light, a contrast disc while dark, a sun while OLED. */
@Composable
fun ThemeToggleButton(mode: ThemeMode, onToggle: () -> Unit) {
    val next = mode.next()
    IconButton(onClick = onToggle) {
        Icon(
            painter = painterResource(
                when (next) {
                    ThemeMode.LIGHT -> R.drawable.ic_theme_light
                    ThemeMode.DARK -> R.drawable.ic_theme_dark
                    ThemeMode.OLED -> R.drawable.ic_theme_oled
                },
            ),
            contentDescription = stringResource(
                when (next) {
                    ThemeMode.LIGHT -> R.string.switch_to_light_theme
                    ThemeMode.DARK -> R.string.switch_to_dark_theme
                    ThemeMode.OLED -> R.string.switch_to_oled_theme
                },
            ),
        )
    }
}
