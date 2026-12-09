package app.aligulacandroid.data.repository

import app.aligulacandroid.data.api.AligulacSource

/**
 * Rows per request for the paged lists. A screen that decides whether another page exists from
 * how many rows it already holds needs these numbers; it reads them here instead of importing
 * the HTTP client.
 */
object PageSize {
    const val RANKINGS = AligulacSource.RANKINGS_PAGE_SIZE
    const val PLAYER_MATCHES = AligulacSource.DEFAULT_PAGE_SIZE
    const val TEAMS = AligulacSource.DEFAULT_PAGE_SIZE
}
