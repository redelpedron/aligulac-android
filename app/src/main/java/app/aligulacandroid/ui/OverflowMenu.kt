package app.aligulacandroid.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.aligulacandroid.R
import app.aligulacandroid.data.settings.AppLanguage
import app.aligulacandroid.data.settings.ThemeMode
import app.aligulacandroid.ui.navigation.LocalBrowseActions
import androidx.compose.material3.HorizontalDivider

/** Opens the TL.net event calendar. Sits just left of [OverflowMenu] in the top bar. */
@Composable
fun CalendarButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(R.drawable.ic_calendar), contentDescription = stringResource(R.string.calendar))
    }
}

/**
 * The three-dots menu: the period, record, earnings and transfer lists, then theme, language and About. The theme entry names the mode you would switch *to* and
 * shows its icon: a moon while light, a contrast disc while dark, a sun while OLED.
 */
@Composable
fun OverflowMenu(mode: ThemeMode, onToggleTheme: () -> Unit, onOpenAbout: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var choosingLanguage by remember { mutableStateOf(false) }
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
            val browse = LocalBrowseActions.current
            listOf(
                Triple(R.string.periods, R.drawable.ic_history, browse.openPeriods),
                Triple(R.string.records, R.drawable.ic_trophy, browse.openRecords),
                Triple(R.string.earnings, R.drawable.ic_payments, browse.openEarnings),
                Triple(R.string.transfers, R.drawable.ic_swap, browse.openTransfers),
            ).forEach { (label, icon, action) ->
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    leadingIcon = { Icon(painterResource(icon), contentDescription = null) },
                    onClick = {
                        expanded = false
                        action()
                    },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.language)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_language), contentDescription = null) },
                onClick = {
                    expanded = false
                    choosingLanguage = true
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
    if (choosingLanguage) LanguageDialog(onDismiss = { choosingLanguage = false })
}

/**
 * "Device language" plus each language the app ships, each named in itself so it can be found
 * whatever the current language is. Picking one restarts the screen in that language.
 */
@Composable
private fun LanguageDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val current = remember { AppLanguage.current(context) }
    val options: List<String?> = listOf(null) + AppLanguage.supported
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.language)) },
        text = {
            Column(
                Modifier
                    .selectableGroup()
                    .verticalScroll(rememberScrollState()),
            ) {
                options.forEach { tag ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = tag == current,
                                role = Role.RadioButton,
                                onClick = {
                                    onDismiss()
                                    if (tag != current) context.findActivity()?.let { AppLanguage.set(it, tag) }
                                },
                            )
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = tag == current, onClick = null)
                        Text(
                            text = tag?.let(AppLanguage::nativeName) ?: stringResource(R.string.device_language),
                            modifier = Modifier.padding(start = 16.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
