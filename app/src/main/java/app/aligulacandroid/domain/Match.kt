package app.aligulacandroid.domain

/** A played match. The sides are in the order the server lists them, A first. */
data class Match(
    val id: Long,
    val date: String,
    val sideA: MatchSide,
    val sideB: MatchSide,
    val offline: Boolean,
    val event: EventRef?,
)

/**
 * One side of a match: who played, the [race] they played in this match (which can differ from
 * the race they are listed with), and their [score].
 */
data class MatchSide(val playerId: Int, val tag: String, val country: String?, val race: String, val score: Int)

/** One page of a match list, and where the next page starts. */
data class MatchPage(val matches: List<Match>, val total: Int?, val next: PageCursor?)

/** Where the next page of a list starts. Opaque to screens: hand it back to the repository unchanged. */
data class PageCursor(val query: Map<String, String>)
