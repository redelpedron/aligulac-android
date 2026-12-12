package app.aligulacandroid.domain

/** A player's ratings in one period, already on the display scale (see [RatingScale]). */
data class RatingPoint(
    val period: Int,
    val rating: Int,
    val vsP: Int,
    val vsT: Int,
    val vsZ: Int,
    val position: Int?,
)

/**
 * Periods are two weeks long and numbered without gaps, so a period's start can be worked out
 * from any one known period. Used to put dates on a rating curve, whose points carry none.
 */
object PeriodCalendar {
    const val DAYS_PER_PERIOD = 14L

    /** Start date of [period], given that [knownPeriod] started on [knownStart]. */
    fun startOf(period: Int, knownPeriod: Int, knownStart: java.time.LocalDate): java.time.LocalDate =
        knownStart.plusDays((period - knownPeriod) * DAYS_PER_PERIOD)
}
