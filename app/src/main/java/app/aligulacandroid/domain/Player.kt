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
