package app.aligulacandroid.data.calendar

import app.aligulacandroid.data.api.AligulacApiException
import app.aligulacandroid.data.api.Fixtures
import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarParserTest {
    private val events = CalendarParser.parse(Fixtures.read("calendar_2026-12.xml"))

    private fun event(id: Int) = events.single { it.id == id }

    private fun feed(vararg eventXml: String, day: Int = 5) =
        """<calendar><month year="2026" num="12"><day num="$day">${eventXml.joinToString("")}</day></month></calendar>"""

    private fun xmlEvent(
        id: Int? = 1,
        title: String? = "Cup",
        hour: String = "10",
        minute: String = "0",
        url: String? = null,
    ) = buildString {
        append("""<event hour="$hour" minute="$minute" over="0"><type>StarCraft 2</type>""")
        if (title != null) append("<title>$title</title>")
        if (id != null) append("<event-id>$id</event-id>")
        if (url != null) append("<liquipedia-url>$url</liquipedia-url>")
        append("</event>")
    }

    @Test
    fun readsEveryFieldOfAnEvent() {
        val e = event(55534)

        assertEquals("Brood War", e.game)
        assertEquals("KCM Race Survival", e.title)
        assertEquals("Season 4 Week 8", e.description)
        assertEquals("https://liquipedia.net/starcraft/KCM/Race_Survival/2026/4", e.url)
        assertTrue(e.isOver)
        assertFalse(event(55543).isOver)
    }

    @Test
    fun readsAllEventsOfTheFixture() {
        assertEquals(8, events.size)
    }

    @Test
    fun feedTimesAreKoreanTime() {
        // 19:00 KST (UTC+9) on 3 December is 10:00 UTC.
        assertEquals(Instant.parse("2026-12-03T10:00:00Z"), event(55534).startsAt)
        // 01:00 KST on the 3rd is still the 2nd in UTC.
        assertEquals(Instant.parse("2026-12-02T16:00:00Z"), event(55548).startsAt)
        // 02:00 KST on the 1st reaches back into November elsewhere.
        assertEquals(Instant.parse("2026-11-30T17:00:00Z"), event(55537).startsAt)
        assertEquals(Instant.parse("2026-12-04T08:30:00Z"), event(55539).startsAt)
    }

    @Test
    fun feedZoneCanBeOverridden() {
        val utc = CalendarParser.parse(Fixtures.read("calendar_2026-12.xml"), ZoneOffset.UTC)

        assertEquals(Instant.parse("2026-12-03T19:00:00Z"), utc.single { it.id == 55534 }.startsAt)
    }

    @Test
    fun decodesXmlEntities() {
        assertEquals("\$1,200 Women's SYT Monthly", event(55539).description)
    }

    @Test
    fun eventWithoutLiquipediaPageHasNoUrl() {
        assertNull(event(55579).url)
    }

    @Test
    fun eventsComeBackSortedByStartTime() {
        val starts = events.map { it.startsAt }

        assertEquals(starts.sorted(), starts)
    }

    @Test
    fun laterDaysListedFirstStillSort() {
        val xml = """<calendar><month year="2026" num="12">
            <day num="20">${xmlEvent(id = 2)}</day>
            <day num="3">${xmlEvent(id = 1)}</day>
        </month></calendar>"""

        assertEquals(listOf(1, 2), CalendarParser.parse(xml).map { it.id })
    }

    @Test
    fun skipsEntriesThatCannotBeUsedButKeepsTheRest() {
        val xml = feed(
            xmlEvent(id = null),
            xmlEvent(title = null, id = 2),
            xmlEvent(id = 3, hour = "ten"),
            xmlEvent(id = 4, hour = "25"),
            xmlEvent(id = 5),
        )
        val parsed = CalendarParser.parse(xml)

        assertEquals(listOf(5), parsed.map { it.id })
    }

    @Test
    fun skipsDaysThatDoNotExist() {
        val xml = """<calendar><month year="2026" num="2"><day num="30">${xmlEvent(id = 1)}</day>
            <day num="28">${xmlEvent(id = 2)}</day></month></calendar>"""

        assertEquals(listOf(2), CalendarParser.parse(xml).map { it.id })
    }

    @Test
    fun duplicateIdsCollapseToOneEvent() {
        val xml = feed(xmlEvent(id = 7), xmlEvent(id = 7, hour = "12"))

        assertEquals(1, CalendarParser.parse(xml).size)
    }

    @Test
    fun onlyWebLinksSurvive() {
        val xml = feed(
            xmlEvent(id = 1, url = "javascript:alert(1)"),
            xmlEvent(id = 2, url = "intent://scan/#Intent;scheme=zxing;end"),
            xmlEvent(id = 3, url = "http://liquipedia.net/starcraft2/X"),
            xmlEvent(id = 4, url = "https://liquipedia.net/starcraft2/Y"),
        )
        val byId = CalendarParser.parse(xml).associateBy { it.id }

        assertNull(byId.getValue(1).url)
        assertNull(byId.getValue(2).url)
        assertEquals("http://liquipedia.net/starcraft2/X", byId.getValue(3).url)
        assertEquals("https://liquipedia.net/starcraft2/Y", byId.getValue(4).url)
    }

    @Test
    fun emptyCalendarHasNoEvents() {
        assertTrue(CalendarParser.parse("<calendar/>").isEmpty())
    }

    @Test
    fun refusesDocumentTypeDeclarations() {
        val xml = """<?xml version="1.0"?><!DOCTYPE calendar [<!ENTITY a "aaaa">]><calendar>&a;</calendar>"""

        assertThrows(AligulacApiException.Malformed::class.java) { CalendarParser.parse(xml) }
    }

    @Test
    fun aBodyThatIsNotTheCalendarIsMalformed() {
        listOf(
            "",
            "not xml at all",
            "<html><body>Just a moment...</body></html>",
            """<calendar><month year="2026" num="12">""", // cut off mid-document
        ).forEach { body ->
            assertThrows(body, AligulacApiException.Malformed::class.java) { CalendarParser.parse(body) }
        }
    }
}
