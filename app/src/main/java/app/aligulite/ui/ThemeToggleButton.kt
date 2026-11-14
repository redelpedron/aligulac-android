package app.aligulite.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.aligulite.R
import app.aligulite.data.settings.ThemeMode

/** Shows the mode you would switch *to*: a sun while dark, a moon while light. */
@Composable
fun ThemeToggleButton(mode: ThemeMode, onToggle: () -> Unit) {
    val switchingToLight = mode == ThemeMode.DARK
    IconButton(onClick = onToggle) {
        Icon(
            painter = painterResource(
                if (switchingToLight) R.drawable.ic_theme_light else R.drawable.ic_theme_dark,
            ),
            contentDescription = stringResource(
                if (switchingToLight) R.string.switch_to_light_theme else R.string.switch_to_dark_theme,
            ),
        )
    }
}
