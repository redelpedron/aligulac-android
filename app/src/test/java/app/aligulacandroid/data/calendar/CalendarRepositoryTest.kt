package app.aligulacandroid.data.calendar

import app.aligulacandroid.data.api.Fixtures
import app.aligulacandroid.data.cache.CachePolicy
import app.aligulacandroid.data.repository.FakeCacheDao
import app.aligulacandroid.domain.RemoteDataException
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class CalendarRepositoryTest {

    private class FakeSource(var body: String = Fixtures.read("calendar_2026-12.xml")) : CalendarSource {
        var failure: RemoteDataException? = null
        var calls = 0

        override suspend fun fetch(): String {
            calls++
            failure?.let { throw it }
            return body
        }
    }

    private val dao = FakeCacheDao()
    private val source = FakeSource()
    private var now = 1_800_000_000_000L
    private val repository = CalendarRepository(source, dao, clock = { now })

    private val network = RemoteDataException.Network(IOException("offline"))

    @Test
    fun firstLoadFetchesParsesAndCaches() = runBlocking {
        val feed = repository.calendar()

        assertEquals(8, feed.events.size)
        assertNull(feed.refreshError)
        assertEquals(now, feed.fetchedAt)
        assertEquals(1, source.calls)
        assertNotNull(dao.responses.values.singleOrNull())
    }

    @Test
    fun freshCacheIsServedWithoutARequest() = runBlocking {
        repository.calendar()
        now += 5 * CachePolicy.MINUTE

        val feed = repository.calendar()

        assertEquals(1, source.calls)
        assertEquals(8, feed.events.size)
    }

    @Test
    fun staleCacheIsRefetched() = runBlocking {
        repository.calendar()
        now += 16 * CachePolicy.MINUTE

        repository.calendar()

        assertEquals(2, source.calls)
    }

    @Test
    fun pullToRefreshWithinAMinuteIsIgnored() = runBlocking {
        repository.calendar()
        now += 30_000

        repository.calendar(force = true)

        assertEquals(1, source.calls)
    }

    @Test
    fun pullToRefreshAfterAMinuteFetches() = runBlocking {
        repository.calendar()
        now += 2 * CachePolicy.MINUTE

        repository.calendar(force = true)

        assertEquals(2, source.calls)
    }

    @Test
    fun failedRefreshFallsBackToTheCacheAndSaysWhy() = runBlocking {
        val first = repository.calendar()
        now += 16 * CachePolicy.MINUTE
        source.failure = network

        val feed = repository.calendar()

        assertEquals(first.events, feed.events)
        assertEquals(first.fetchedAt, feed.fetchedAt)
        assertSame(network, feed.refreshError)
    }

    @Test
    fun failureWithNothingCachedIsThrown() = runBlocking {
        source.failure = network

        try {
            repository.calendar()
            fail("expected the network error")
        } catch (e: RemoteDataException.Network) {
            assertSame(network, e)
        }
    }

    @Test
    fun aBadBodyIsNeverCached() = runBlocking {
        source.body = "<html>Just a moment...</html>"

        try {
            repository.calendar()
            fail("expected a malformed response")
        } catch (e: RemoteDataException.Malformed) {
            assertTrue(dao.responses.isEmpty())
        }
    }

    @Test
    fun aBadBodyDoesNotReplaceAGoodCacheEntry() = runBlocking {
        val first = repository.calendar()
        now += 16 * CachePolicy.MINUTE
        source.body = "<html>Just a moment...</html>"

        val feed = repository.calendar()

        assertEquals(first.events, feed.events)
        assertTrue(feed.refreshError is RemoteDataException.Malformed)
    }

    @Test
    fun anUnreadableCacheEntryIsRefetched() = runBlocking {
        repository.calendar()
        val key = dao.responses.keys.single()
        dao.responses[key] = dao.responses.getValue(key).copy(json = "garbage")

        val feed = repository.calendar()

        assertEquals(2, source.calls)
        assertEquals(8, feed.events.size)
    }

    @Test
    fun afterAFailureAnAutomaticLoadUsesTheCacheWithoutARequest() = runBlocking {
        val first = repository.calendar()
        now += 16 * CachePolicy.MINUTE
        source.failure = network
        repository.calendar()

        now += 1_000
        val feed = repository.calendar()

        assertEquals(first.events, feed.events)
        assertSame(network, feed.refreshError)
        assertEquals(2, source.calls)
    }

    @Test
    fun pullToRefreshStillTriesAfterAFailure() = runBlocking {
        repository.calendar()
        now += 16 * CachePolicy.MINUTE
        source.failure = network
        repository.calendar()

        now += CachePolicy.MINUTE
        source.failure = null
        val feed = repository.calendar(force = true)

        assertNull(feed.refreshError)
        assertEquals(3, source.calls)
    }
}

