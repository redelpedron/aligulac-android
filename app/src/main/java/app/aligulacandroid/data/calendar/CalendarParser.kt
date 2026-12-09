package app.aligulacandroid.data.calendar

import app.aligulacandroid.data.api.AligulacApiException
import java.io.IOException
import java.io.StringReader
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.xml.sax.InputSource
import org.xml.sax.SAXException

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

/**
 * Reads `https://tl.net/calendar/xml/calendar.xml`:
 * `<calendar><month year num><day num><event hour minute over>` with `type`, `title`,
 * `description`, `event-id` and an optional `liquipedia-url` inside each event.
 */
object CalendarParser {
    /**
     * TL.net's clock is Korean Standard Time (tl.net/forum/news-archive/57693) and the feed's
     * hour/minute attributes carry no zone of their own. Checked against Liquipedia start times
     * for the same events. If TL ever changes this, this is the one line to change.
     */
    val FEED_ZONE: ZoneId = ZoneId.of("Asia/Seoul")

    /**
     * Events sorted by start time. An event missing an id, title or valid date is skipped, so one
     * bad entry doesn't blank the calendar; a body that isn't the calendar at all is
     * [AligulacApiException.Malformed].
     */
    fun parse(xml: String, feedZone: ZoneId = FEED_ZONE): List<CalendarEvent> {
        // The feed has no use for a DTD. Refusing one rules out entity-expansion tricks without
        // depending on which XML parser the platform ships.
        if (xml.contains("<!DOCTYPE", ignoreCase = true) || xml.contains("<!ENTITY", ignoreCase = true)) {
            throw AligulacApiException.Malformed(IllegalArgumentException("DTD not allowed"))
        }
        val root = try {
            DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(InputSource(StringReader(xml)))
                .documentElement
        } catch (e: SAXException) {
            throw AligulacApiException.Malformed(e)
        } catch (e: IOException) {
            throw AligulacApiException.Malformed(e)
        }
        if (root.tagName != "calendar") {
            throw AligulacApiException.Malformed(IllegalArgumentException("root element is <${root.tagName}>"))
        }

        val events = ArrayList<CalendarEvent>()
        for (month in root.childElements("month")) {
            val year = month.getAttribute("year").toIntOrNull() ?: continue
            val monthNumber = month.getAttribute("num").toIntOrNull() ?: continue
            for (day in month.childElements("day")) {
                val dayNumber = day.getAttribute("num").toIntOrNull() ?: continue
                for (element in day.childElements("event")) {
                    parseEvent(element, year, monthNumber, dayNumber, feedZone)?.let { events.add(it) }
                }
            }
        }
        // Ids are the list keys on screen, so they must be unique.
        return events.distinctBy { it.id }.sortedBy { it.startsAt }
    }

    private fun parseEvent(element: Element, year: Int, month: Int, day: Int, zone: ZoneId): CalendarEvent? {
        val id = element.childText("event-id")?.toIntOrNull() ?: return null
        val title = element.childText("title") ?: return null
        val hour = element.getAttribute("hour").toIntOrNull() ?: return null
        val minute = element.getAttribute("minute").toIntOrNull() ?: return null
        val startsAt = try {
            LocalDateTime.of(year, month, day, hour, minute).atZone(zone).toInstant()
        } catch (e: DateTimeException) {
            return null
        }
        return CalendarEvent(
            id = id,
            startsAt = startsAt,
            game = element.childText("type").orEmpty(),
            title = title,
            description = element.childText("description").orEmpty(),
            // The URL comes from a third party and goes to an ACTION_VIEW intent: web links only.
            url = element.childText("liquipedia-url")?.takeIf { it.startsWith("https://") || it.startsWith("http://") },
            isOver = element.getAttribute("over") == "1",
        )
    }

    private fun Element.childElements(tag: String): List<Element> {
        val nodes = childNodes
        return (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }.filter { it.tagName == tag }
    }

    private fun Element.childText(tag: String): String? =
        childElements(tag).firstOrNull()?.textContent?.trim()?.takeIf { it.isNotEmpty() }
}
