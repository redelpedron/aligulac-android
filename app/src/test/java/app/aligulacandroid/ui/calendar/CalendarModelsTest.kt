package app.aligulacandroid.ui.calendar

import app.aligulacandroid.data.calendar.CalendarEvent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarModelsTest {
    private val manila = ZoneId.of("Asia/Manila") // UTC+8, no daylight saving
    private val today = LocalDate.of(2026, 12, 9)

    private fun event(id: Int, at: String, title: String = "Cup", game: String = "StarCraft 2", over: Boolean = false) =
        CalendarEvent(id, Instant.parse(at), game, title, "desc $id", "https://liquipedia.net/$id", over)

    private fun CalendarUi.headers() = rows.filterIsInstance<CalendarRowUi.DayHeader>()
    private fun CalendarUi.events() = rows.filterIsInstance<CalendarRowUi.Event>()

    @Test
    fun groupsEventsUnderTheViewersDays() {
        val ui = buildCalendarUi(
            listOf(
                event(1, "2026-12-08T10:00:00Z"), // 18:00 on the 8th in Manila
                event(2, "2026-12-08T17:00:00Z"), // 01:00 on the 9th in Manila
                event(3, "2026-12-09T05:00:00Z"), // 13:00 on the 9th
            ),
            manila,
            today,
        )

        assertEquals(listOf(LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 9)), ui.headers().map { it.date })
        assertEquals(
            listOf("header", "event", "header", "event", "event"),
            ui.rows.map { if (it is CalendarRowUi.DayHeader) "header" else "event" },
        )
        assertEquals(listOf(1, 2, 3), ui.events().map { it.id })
    }

    @Test
    fun timesAreInTheViewersZone() {
        val events = listOf(event(1, "2026-12-08T17:00:00Z"))

        assertEquals("01:00", buildCalendarUi(events, manila, today).events().single().time)
        assertEquals("17:00", buildCalendarUi(events, ZoneOffset.UTC, today).events().single().time)
    }

    @Test
    fun theSameInstantLandsOnDifferentDaysInDifferentZones() {
        val events = listOf(event(1, "2026-12-08T17:00:00Z"))

        assertEquals(LocalDate.of(2026, 12, 9), buildCalendarUi(events, manila, today).headers().single().date)
        assertEquals(
            LocalDate.of(2026, 12, 8),
            buildCalendarUi(events, ZoneId.of("America/New_York"), today).headers().single().date,
        )
    }

    @Test
    fun todayIsMarkedAndScrolledTo() {
        val ui = buildCalendarUi(
            listOf(
                event(1, "2026-12-07T05:00:00Z"),
                event(2, "2026-12-09T05:00:00Z"),
                event(3, "2026-12-09T09:00:00Z"),
                event(4, "2026-12-12T05:00:00Z"),
            ),
            manila,
            today,
        )

        val todayHeader = ui.headers().single { it.isToday }
        assertEquals(LocalDate.of(2026, 12, 9), todayHeader.date)
        assertTrue(todayHeader.label.endsWith("Today"))
        assertEquals(ui.rows.indexOf(todayHeader), ui.todayIndex)
        assertFalse(ui.headers().first().isToday)
    }

    @Test
    fun withNothingOnTodayTheNextDayWithEventsIsScrolledTo() {
        val ui = buildCalendarUi(
            listOf(event(1, "2026-12-07T05:00:00Z"), event(2, "2026-12-12T05:00:00Z")),
            manila,
            today,
        )

        assertTrue(ui.headers().none { it.isToday })
        assertEquals(ui.rows.indexOf(ui.headers().last()), ui.todayIndex)
        assertEquals(LocalDate.of(2026, 12, 12), (ui.rows[ui.todayIndex] as CalendarRowUi.DayHeader).date)
    }

    @Test
    fun onceTheMonthIsPastTheLastDayIsShown() {
        val ui = buildCalendarUi(
            listOf(event(1, "2026-12-01T05:00:00Z"), event(2, "2026-12-03T05:00:00Z")),
            manila,
            today,
        )

        assertEquals(LocalDate.of(2026, 12, 3), (ui.rows[ui.todayIndex] as CalendarRowUi.DayHeader).date)
    }

    @Test
    fun emptyFeedHasNoRowsAndStartsAtTheTop() {
        val ui = buildCalendarUi(emptyList(), manila, today)

        assertTrue(ui.rows.isEmpty())
        assertEquals(0, ui.todayIndex)
    }

    @Test
    fun unsortedInputStillComesOutInOrder() {
        val ui = buildCalendarUi(
            listOf(event(2, "2026-12-12T05:00:00Z"), event(1, "2026-12-10T05:00:00Z")),
            manila,
            today,
        )

        assertEquals(listOf(1, 2), ui.events().map { it.id })
    }

    @Test
    fun gamesGetShortTagsAndUnknownOnesPassThrough() {
        val ui = buildCalendarUi(
            listOf(
                event(1, "2026-12-10T05:00:00Z", game = "StarCraft 2"),
                event(2, "2026-12-10T06:00:00Z", game = "Brood War"),
                event(3, "2026-12-10T07:00:00Z", game = "Warcraft III"),
            ),
            manila,
            today,
        )

        assertEquals(listOf("SC2", "BW", "Warcraft III"), ui.events().map { it.game })
    }

    @Test
    fun rowKeysAreUnique() {
        val ui = buildCalendarUi(
            listOf(event(1, "2026-12-09T05:00:00Z"), event(2, "2026-12-09T06:00:00Z"), event(3, "2026-12-10T06:00:00Z")),
            manila,
            today,
        )

        assertEquals(ui.rows.size, ui.rows.map { it.key }.toSet().size)
    }

    @Test
    fun itCarriesOverAndUrlThrough() {
        val e = buildCalendarUi(listOf(event(5, "2026-12-09T05:00:00Z", over = true)), manila, today).events().single()

        assertTrue(e.isOver)
        assertEquals("https://liquipedia.net/5", e.url)
    }

    @Test
    fun offsetLabelNamesTheZone() {
        val at = Instant.parse("2026-12-09T00:00:00Z")

        assertEquals("UTC+08:00", utcOffsetLabel(manila, at))
        assertEquals("UTC-05:00", utcOffsetLabel(ZoneId.of("America/New_York"), at))
        assertEquals("UTC", utcOffsetLabel(ZoneOffset.UTC, at))
    }
}
