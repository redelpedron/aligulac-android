package app.aligulacandroid.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.aligulacandroid.R
import app.aligulacandroid.data.settings.ThemeMode

/** Opens the TL.net event calendar. Sits just left of [OverflowMenu] in the top bar. */
@Composable
fun CalendarButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(R.drawable.ic_calendar), contentDescription = stringResource(R.string.calendar))
    }
}

/**
 * The three-dots menu: theme and About. The theme entry names the mode you would switch *to* and
 * shows its icon: a moon while light, a contrast disc while dark, a sun while OLED.
 */
@Composable
fun OverflowMenu(mode: ThemeMode, onToggleTheme: () -> Unit, onOpenAbout: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val next = mode.next()
    // Anchors the menu to the button instead of the whole top bar.
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(painterResource(R.drawable.ic_more_vert), contentDescription = stringResource(R.string.more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(
                            when (next) {
                                ThemeMode.LIGHT -> R.string.switch_to_light_theme
                                ThemeMode.DARK -> R.string.switch_to_dark_theme
                                ThemeMode.OLED -> R.string.switch_to_oled_theme
                            },
                        ),
                    )
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(
                            when (next) {
                                ThemeMode.LIGHT -> R.drawable.ic_theme_light
                                ThemeMode.DARK -> R.drawable.ic_theme_dark
                                ThemeMode.OLED -> R.drawable.ic_theme_oled
                            },
                        ),
                        contentDescription = null,
                    )
                },
                onClick = {
                    expanded = false
                    onToggleTheme()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.about_and_licences)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_info), contentDescription = null) },
                onClick = {
                    expanded = false
                    onOpenAbout()
                },
            )
        }
    }
}
