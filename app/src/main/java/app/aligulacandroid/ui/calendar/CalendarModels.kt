package app.aligulacandroid.ui.calendar

import app.aligulacandroid.data.calendar.CalendarEvent
import app.aligulacandroid.ui.model.dayLabel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The calendar as one flat list (a header per day, then that day's events), so a scroll index is one number. */
sealed interface CalendarRowUi {
    /** Unique across the list; it is the LazyColumn key. */
    val key: String

    data class DayHeader(val date: LocalDate, val label: String, val isToday: Boolean) : CalendarRowUi {
        override val key: String = "day-$date"
    }

    data class Event(
        val id: Int,
        /** Start time in the viewer's zone. */
        val time: String,
        val title: String,
        val description: String,
        /** Short game tag such as "SC2". */
        val game: String,
        val isOver: Boolean,
        val url: String?,
    ) : CalendarRowUi {
        override val key: String = "event-$id"
    }
}

data class CalendarUi(
    val rows: List<CalendarRowUi>,
    /** Index of today's header, or of the next day that has events; the last day once the month is past. */
    val todayIndex: Int,
)

private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

/** Days are the viewer's days: an event at 02:00 Korean time may fall on the previous evening elsewhere. */
fun buildCalendarUi(events: List<CalendarEvent>, zone: ZoneId, today: LocalDate): CalendarUi {
    val rows = ArrayList<CalendarRowUi>()
    var todayIndex: Int? = null
    var lastHeader = 0
    // Sorted by instant, so the viewer's dates come out in order too and groupBy keeps them that way.
    events
        .sortedBy { it.startsAt }
        .groupBy { it.startsAt.atZone(zone).toLocalDate() }
        .forEach { (date, dayEvents) ->
            lastHeader = rows.size
            if (todayIndex == null && date >= today) todayIndex = rows.size
            rows += CalendarRowUi.DayHeader(
                date = date,
                label = dayLabel(date) + if (date == today) " · Today" else "",
                isToday = date == today,
            )
            dayEvents.forEach { event ->
                rows += CalendarRowUi.Event(
                    id = event.id,
                    time = TIME_FORMAT.format(event.startsAt.atZone(zone)),
                    title = event.title,
                    description = event.description,
                    game = gameTag(event.game),
                    isOver = event.isOver,
                    url = event.url,
                )
            }
        }
    return CalendarUi(rows, todayIndex ?: lastHeader)
}

private fun gameTag(game: String): String = when (game) {
    "StarCraft 2" -> "SC2"
    "Brood War" -> "BW"
    else -> game
}

/** "UTC+08:00" for the zone's offset at [at]; the feed's times are shown in this zone. */
fun utcOffsetLabel(zone: ZoneId, at: Instant): String {
    val offset = zone.rules.getOffset(at)
    return if (offset.totalSeconds == 0) "UTC" else "UTC${offset.id}"
}
