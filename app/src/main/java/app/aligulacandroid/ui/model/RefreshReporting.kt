package app.aligulacandroid.ui.model

import app.aligulacandroid.data.repository.RefreshResult

/**
 * What to tell the user about a refresh, if anything. A refresh the screen started by itself
 * (opening it, switching a filter) that fails while saved data is on screen stays quiet: the data
 * is still there and the next visit tries again. Pull-to-refresh, and a failure that leaves
 * nothing to show, are reported.
 */
fun RefreshResult.messageFor(userInitiated: Boolean) =
    if (!userInitiated && this is RefreshResult.Failed && hasCachedData) null else userMessage()
