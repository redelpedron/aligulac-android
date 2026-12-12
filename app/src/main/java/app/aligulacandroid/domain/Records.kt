package app.aligulacandroid.domain

/** A Hall of Fame place: accumulated domination over the player's best stretch of periods. */
data class HallOfFameEntry(
    val rank: Int,
    val player: PlayerRef,
    val domination: Double,
    /** First and last day of that stretch, in text form. */
    val from: String?,
    val to: String?,
)

/** One of the highest ratings ever reached; [date] is the end of the period it was reached in. */
data class PeakRecord(val player: PlayerRef, val rating: Int, val period: Int, val date: String?)

data class PeakRecords(
    val overall: List<PeakRecord>,
    val vsP: List<PeakRecord>,
    val vsT: List<PeakRecord>,
    val vsZ: List<PeakRecord>,
)

/** A whole rating curve, for the top players of all time. */
data class RatingTrajectory(val player: PlayerRef, val peak: Int, val points: List<TrajectoryPoint>)

data class TrajectoryPoint(val period: Int, val rating: Int, val date: String?)

/** A place on the prize money list, in whole US dollars. */
data class EarningsEntry(val rank: Int, val player: PlayerRef, val usd: Long)

data class EarningsPage(val entries: List<EarningsEntry>, val total: Int?, val nextOffset: Int?, val totalUsd: Long?)

/** A roster change: the player joined and/or left the listed teams on [date]. */
data class Transfer(val player: PlayerRef, val date: String?, val joined: List<TeamRef>, val left: List<TeamRef>)
