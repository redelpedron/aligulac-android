package app.aligulacandroid.ui.lists

import app.aligulacandroid.domain.RemoteDataException
import app.aligulacandroid.ui.model.userMessage
import app.aligulacandroid.ui.text.UiText

/** What a screen that loads one thing shows: the thing once it's there, a spinner, an error. */
data class Loadable<T>(val data: T? = null, val loading: Boolean = false, val error: UiText? = null)

/** Runs [block], keeping the old data on failure and reporting why. */
suspend fun <T> Loadable<T>.reload(block: suspend () -> T): Loadable<T> =
    try {
        Loadable(data = block())
    } catch (e: RemoteDataException) {
        copy(loading = false, error = e.userMessage())
    }
