package app.aligulacandroid.domain

/** The record between two players, and their most recent meetings. */
data class HeadToHead(
    val playerA: HeadToHeadPlayer,
    val playerB: HeadToHeadPlayer,
    val matchesA: Int,
    val matchesB: Int,
    val gamesA: Int,
    val gamesB: Int,
    /** Meetings newest first, one page at a time. */
    val meetings: MatchPage,
)

/** [name] is the display name when there is one, else the real name; null when neither is known. */
data class HeadToHeadPlayer(val id: Int, val tag: String, val race: String, val country: String?, val name: String?)
