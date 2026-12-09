package app.aligulacandroid.data.calendar

import app.aligulacandroid.data.api.AligulacApiException
import app.aligulacandroid.data.api.HttpTransport
import java.io.IOException

/** What [CalendarRepository] needs from the network; tests supply a fake. */
interface CalendarSource {
    /** The raw feed body. Failures surface as [AligulacApiException] like the rest of the data layer. */
    suspend fun fetch(): String
}

/** TL.net's calendar feed. A different host from Aligulac, so it does not share the API's request gate. */
class TlCalendarSource(
    private val transport: HttpTransport,
    private val userAgent: String,
    private val url: String = FEED_URL,
) : CalendarSource {

    override suspend fun fetch(): String {
        val response = try {
            transport.get(url, mapOf("Accept" to "application/xml, text/xml", "User-Agent" to userAgent))
        } catch (e: IOException) {
            throw AligulacApiException.Network(e)
        }
        if (response.code !in 200..299) throw AligulacApiException.Http(response.code, null)
        return response.body
    }

    companion object {
        const val FEED_URL = "https://tl.net/calendar/xml/calendar.xml"
    }
}
