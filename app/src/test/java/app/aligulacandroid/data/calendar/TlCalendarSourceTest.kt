package app.aligulacandroid.data.calendar

import app.aligulacandroid.data.api.AligulacApiException
import app.aligulacandroid.data.api.HttpResponse
import app.aligulacandroid.data.api.HttpTransport
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TlCalendarSourceTest {

    private class FakeTransport(private val respond: () -> HttpResponse) : HttpTransport {
        var url: String? = null
        var headers: Map<String, String> = emptyMap()

        override suspend fun get(url: String, headers: Map<String, String>): HttpResponse {
            this.url = url
            this.headers = headers
            return respond()
        }
    }

    @Test
    fun requestsTheFeedWithAUserAgent() = runBlocking {
        val transport = FakeTransport { HttpResponse(200, emptyMap(), "<calendar/>") }

        val body = TlCalendarSource(transport, userAgent = "test-agent").fetch()

        assertEquals("<calendar/>", body)
        assertEquals("https://tl.net/calendar/xml/calendar.xml", transport.url)
        assertEquals("test-agent", transport.headers["User-Agent"])
    }

    @Test
    fun nonSuccessStatusIsAnHttpError() {
        val transport = FakeTransport { HttpResponse(503, emptyMap(), "busy") }

        val e = assertThrows(AligulacApiException.Http::class.java) {
            runBlocking { TlCalendarSource(transport, "test").fetch() }
        }

        assertEquals(503, e.status)
    }

    @Test
    fun ioFailureIsANetworkError() {
        val transport = FakeTransport { throw IOException("offline") }

        assertThrows(AligulacApiException.Network::class.java) {
            runBlocking { TlCalendarSource(transport, "test").fetch() }
        }
    }
}
