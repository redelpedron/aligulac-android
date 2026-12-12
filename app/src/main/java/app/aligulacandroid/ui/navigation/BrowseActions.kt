package app.aligulacandroid.ui.navigation

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Where the overflow menu's list entries go. Provided once at the top of the app, so every
 * screen's menu offers them without each screen passing them along.
 */
data class BrowseActions(
    val openPeriods: () -> Unit = {},
    val openRecords: () -> Unit = {},
    val openEarnings: () -> Unit = {},
    val openTransfers: () -> Unit = {},
)

val LocalBrowseActions = staticCompositionLocalOf { BrowseActions() }
