package app.aligulacandroid.data.api

import app.aligulacandroid.domain.RemoteDataException
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class AligulacApiTest {

    private class Recorded(val url: String, val headers: Map<String, String>)

    /** Serves queued responses in order and records what was asked for. */
    private class FakeTransport : HttpTransport {
        val requests = mutableListOf<Recorded>()
        private val queue = ArrayDeque<() -> HttpResponse>()

        fun respond(code: Int = 200, body: String = "{}", headers: Map<String, String> = emptyMap()) {
            queue += { HttpResponse(code, headers, body) }
        }

        fun fail(e: IOException) {
            queue += { throw e }
        }

        override suspend fun get(url: String, headers: Map<String, String>): HttpResponse {
            requests += Recorded(url, headers)
            return queue.removeFirst().invoke()
        }
    }

    private fun api(transport: HttpTransport, token: String? = null) = AligulacApi(
        transport = transport,
        baseUrl = "https://api.aligulac.com/v1/",
        token = token,
        userAgent = "AligulacAndroid/test",
        gate = RequestGate(minIntervalMillis = 0, clock = { 0L }, sleep = {}),
    )

    @Test
    fun buildsPathAndQueryAgainstBaseUrl() = runBlocking {
        val transport = FakeTransport().apply { respond(body = Fixtures.read("player_485_matches.json")) }

        val page = api(transport).playerMatches(485, limit = 2)

        assertEquals(
            "https://api.aligulac.com/v1/players/485/matches?limit=2&offset=0",
            transport.requests.single().url,
        )
        assertEquals(2, page.data.size)
    }

    @Test
    fun baseUrlWithoutTrailingSlashStillWorks() {
        val api = AligulacApi(FakeTransport(), "https://api.aligulac.com/v1", null, "ua")
        assertEquals("https://api.aligulac.com/v1/periods/latest", api.url("periods/latest", emptyList()))
    }

    @Test
    fun omitsNullParametersAndEncodesBatchIds() = runBlocking {
        val transport = FakeTransport().apply { respond(body = """{"data":[],"page":{}}""") }

        api(transport).players(ids = listOf(485, 49), limit = 50)

        assertEquals(
            "https://api.aligulac.com/v1/players?id%5Bin%5D=485,49&limit=50&offset=0",
            transport.requests.single().url,
        )
    }

    @Test
    fun encodesSpacesInSearch() = runBlocking {
        val transport = FakeTransport().apply { respond(body = Fixtures.read("search_serral.json")) }

        api(transport).search("son of serral")

        assertEquals("https://api.aligulac.com/v1/search?q=son%20of%20serral", transport.requests.single().url)
    }

    @Test
    fun sendsUserAgentAndNoAuthorizationWhenAnonymous() = runBlocking {
        val transport = FakeTransport().apply { respond(body = Fixtures.read("periods_latest.json")) }

        api(transport, token = null).latestPeriod()

        val headers = transport.requests.single().headers
        assertEquals("AligulacAndroid/test", headers["User-Agent"])
        assertEquals("application/json", headers["Accept"])
        assertFalse(headers.containsKey("Authorization"))
    }

    @Test
    fun sendsBearerTokenWhenConfigured() = runBlocking {
        val transport = FakeTransport().apply { respond(body = Fixtures.read("periods_latest.json")) }

        api(transport, token = "alg:me:1:secret:mac").latestPeriod()

        assertEquals("Bearer alg:me:1:secret:mac", transport.requests.single().headers["Authorization"])
    }

    @Test
    fun notFoundCarriesProblemBody() = runBlocking {
        val transport = FakeTransport().apply {
            respond(code = 404, body = """{"title":"Not Found","status":404,"detail":"Unknown id."}""")
        }
        try {
            api(transport).player(999_999)
            fail("expected Http")
        } catch (e: RemoteDataException.Http) {
            assertEquals(404, e.status)
            assertEquals("Not Found", e.title)
        }
    }

    @Test
    fun rateLimitedUsesRetryAfterHeaderAndBlocksFollowUps() = runBlocking {
        val transport = FakeTransport().apply {
            respond(code = 429, body = Fixtures.read("problem_429.json"), headers = mapOf("Retry-After" to "45"))
        }
        // Real clock arithmetic with a frozen clock: the 45 s block outlasts the 15 s max wait.
        val api = api(transport)

        try {
            api.latestPeriod()
            fail("expected RateLimited")
        } catch (e: RemoteDataException.RateLimited) {
            assertEquals(45L, e.retryAfterSeconds)
        }
        try {
            api.latestPeriod()
            fail("expected RateLimited without a second request")
        } catch (e: RemoteDataException.RateLimited) {
            assertEquals(1, transport.requests.size)
        }
    }

    @Test
    fun rateLimitedFallsBackToProblemRetryAfter() = runBlocking {
        val transport = FakeTransport().apply { respond(code = 429, body = Fixtures.read("problem_429.json")) }
        try {
            api(transport).latestPeriod()
            fail("expected RateLimited")
        } catch (e: RemoteDataException.RateLimited) {
            assertEquals(30L, e.retryAfterSeconds)
        }
    }

    @Test
    fun malformedBodyIsReportedNotCrashed() = runBlocking {
        val transport = FakeTransport().apply { respond(body = """{"unexpected":true}""") }
        try {
            api(transport).latestPeriod()
            fail("expected Malformed")
        } catch (e: RemoteDataException.Malformed) {
            assertTrue(e.message!!.startsWith("Unexpected response"))
        }
    }

    @Test
    fun networkFailureIsWrapped() = runBlocking {
        val transport = FakeTransport().apply { fail(IOException("offline")) }
        try {
            api(transport).latestPeriod()
            fail("expected Network")
        } catch (e: RemoteDataException.Network) {
            assertTrue(e.cause is IOException)
        }
    }

    @Test
    fun predictionRejectsEvenBestOfWithoutCallingTheServer() {
        val transport = FakeTransport()
        try {
            runBlocking { api(transport).predictMatch(485, 49, bestOf = 4) }
            fail("expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertTrue(transport.requests.isEmpty())
        }
    }

    @Test
    fun predictionQuery() = runBlocking {
        val transport = FakeTransport().apply {
            respond(body = """{"players":[{"id":49,"tag":"Maru","race":"T"},{"id":485,"tag":"Serral","race":"Z"}],"proba":0.4,"probb":0.6}""")
        }

        val prediction = api(transport).predictMatch(49, 485, bestOf = 7)

        assertEquals("https://api.aligulac.com/v1/predictions/match?players=49,485&bo=7", transport.requests.single().url)
        assertEquals(0.6, prediction.probb, 1e-9)
        assertNull(prediction.rta)
    }
}
