package app.aligulacandroid.domain

/**
 * A player as the profile and the team rosters show them. The fields from [aliases] down arrive with
 * the detail fetch, so until [hasDetail] is true they are empty rather than known to be empty.
 */
data class Player(
    val id: Int,
    val tag: String,
    val race: String,
    val country: String?,
    val name: String? = null,
    val aliases: List<String> = emptyList(),
    /** Raw rating values (see [RatingScale]); null while unrated or before the detail fetch. */
    val rating: Double? = null,
    val ratingVsP: Double? = null,
    val ratingVsT: Double? = null,
    val ratingVsZ: Double? = null,
    val totalEarnings: Long? = null,
    val teamId: Int? = null,
    val teamName: String? = null,
    /** Place on the current overall list and on each versus-race list. */
    val position: Int? = null,
    val positionVsP: Int? = null,
    val positionVsT: Int? = null,
    val positionVsZ: Int? = null,
    /** Recent games won and lost; null before the detail fetch or when the server sent none. */
    val form: Form? = null,
    /** Earlier teams, newest first. */
    val pastTeams: List<TeamSpell> = emptyList(),
    /** Whether the detail fetch has landed, so a missing [rating] means the player is unrated. */
    val hasDetail: Boolean = false,
)

/** A player on a team's roster; staff are listed with [playing] false. */
data class TeamMember(
    val playerId: Int,
    val tag: String,
    val race: String,
    val country: String?,
    val name: String?,
    val playing: Boolean,
)

/** Games won and lost. */
data class WinLoss(val wins: Int, val losses: Int) {
    val games: Int get() = wins + losses
}

/** Recent form, counted from [since] (a date in text form) to now. */
data class Form(
    val overall: WinLoss,
    val vsP: WinLoss,
    val vsT: WinLoss,
    val vsZ: WinLoss,
    val since: String?,
)

/** A stretch a player spent on a team; dates in text form, [end] null while ongoing. */
data class TeamSpell(val teamId: Int, val teamName: String, val start: String?, val end: String?)

/** Just enough to show and open a player. */
data class PlayerRef(val id: Int, val tag: String, val race: String, val country: String?)
