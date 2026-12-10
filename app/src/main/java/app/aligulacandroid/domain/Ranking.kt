package app.aligulacandroid.domain

/**
 * One row of the player rankings. The ratings are the server's raw values (see [RatingScale] for
 * the numbers Aligulac displays); [displayRating] is the one the server already scaled.
 */
data class RankingEntry(
    /** Position in the list shown, 1-based. */
    val rank: Int,
    val playerId: Int,
    val tag: String,
    val race: String,
    val country: String?,
    /** Tag of the player's current team, when there is one. */
    val team: String?,
    val displayRating: Int,
    val rating: Double,
    val ratingVsP: Double,
    val ratingVsT: Double,
    val ratingVsZ: Double,
    /** Change since the previous period, raw scale; null when unknown. */
    val ratingDiff: Double?,
)
