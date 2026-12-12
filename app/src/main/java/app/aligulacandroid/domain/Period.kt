package app.aligulacandroid.domain

/**
 * A rating period: the span of play that one ranking list was computed from. The counts and the
 * race dominance figures come only with the period list.
 */
data class Period(
    val id: Int,
    val startDate: String?,
    val endDate: String?,
    val numGames: Int? = null,
    val newPlayers: Int? = null,
    val returningPlayers: Int? = null,
    /** How strongly each race performed in the period; 1 is even, higher is stronger. */
    val dominanceP: Double? = null,
    val dominanceT: Double? = null,
    val dominanceZ: Double? = null,
)

/** One page of the period list, newest first; [nextOffset] null on the last page. */
data class PeriodPage(val periods: List<Period>, val total: Int?, val nextOffset: Int?)
