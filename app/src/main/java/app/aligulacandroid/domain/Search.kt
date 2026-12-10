package app.aligulacandroid.domain

/** What a search found, grouped by kind. */
data class SearchResults(
    val query: String,
    val players: List<SearchPlayer>,
    val teams: List<TeamRef>,
    val events: List<EventRef>,
)

data class SearchPlayer(
    val id: Int,
    val tag: String,
    val race: String,
    val country: String?,
    val name: String?,
    val teams: List<TeamRef>,
)

/** A team as listed next to a player or in results; [shortname] is the tag people use, when there is one. */
data class TeamRef(val id: Int, val name: String, val shortname: String?)

data class EventRef(val id: Int, val fullname: String)
