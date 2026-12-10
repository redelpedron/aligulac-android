package app.aligulacandroid.domain

import java.time.LocalDate

/** A day's matches grouped by event, with the neighbouring days that have results. */
data class DayResults(
    val date: LocalDate,
    val matchCount: Int,
    val groups: List<EventMatches>,
    /** Nearest earlier and later days with results, when the server knows them. */
    val previousDate: LocalDate?,
    val nextDate: LocalDate?,
)

data class EventMatches(val event: EventRef, val matches: List<Match>)
