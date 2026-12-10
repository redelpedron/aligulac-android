package app.aligulacandroid.domain

/** A team's page. The scores are null for teams Aligulac does not score. */
data class Team(
    val id: Int,
    val name: String,
    val shortName: String?,
    /** Mean rating on the raw scale. The server sends -10 for teams with fewer than 5 rated players. */
    val meanRating: Double?,
    val smallRoster: Boolean,
    val allKillScore: Double?,
    val proleagueScore: Double?,
    /** Dates in text form, when known. */
    val founded: String?,
    val disbanded: String?,
)

/** A team's row in a ranking list, which also says how many players it has. */
data class TeamStanding(
    val teamId: Int,
    val name: String,
    val shortName: String?,
    val active: Boolean,
    val meanRating: Double?,
    val smallRoster: Boolean,
    val allKillScore: Double?,
    val proleagueScore: Double?,
    val playerCount: Int?,
)
