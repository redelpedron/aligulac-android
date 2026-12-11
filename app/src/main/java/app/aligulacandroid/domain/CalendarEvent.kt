package app.aligulacandroid.domain

import java.time.Instant

/** One entry of the TL.net event calendar. */
data class CalendarEvent(
    val id: Int,
    val startsAt: Instant,
    /** "StarCraft 2" or "Brood War", as the feed names it. */
    val game: String,
    val title: String,
    val description: String,
    /** Always http(s); null when the feed has no page for the event. */
    val url: String?,
    /** The feed's own flag. TL's editors set it by hand, so it can lag behind the clock. */
    val isOver: Boolean,
)
