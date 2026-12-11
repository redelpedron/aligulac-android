package app.aligulacandroid.data.calendar

import app.aligulacandroid.data.cache.CachePolicies
import app.aligulacandroid.data.cache.FailureBackoff
import app.aligulacandroid.data.db.CacheDao
import app.aligulacandroid.data.db.ResponseCacheEntity
import app.aligulacandroid.domain.CalendarEvent
import app.aligulacandroid.domain.RemoteDataException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * @property refreshError why newer data could not be fetched; set when [events] come from the
 * cache because the request failed.
 */
data class CalendarFeed(
    val events: List<CalendarEvent>,
    val fetchedAt: Long,
    val refreshError: RemoteDataException? = null,
)

/**
 * The feed body is kept in the same `response_cache` table as other whole responses (its column
 * is called `json`, but it is just text), so the calendar also opens offline.
 */
class CalendarRepository(
    private val source: CalendarSource,
    private val dao: CacheDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    // One fetch at a time: a screen opening while another refreshes reuses its result.
    private val lock = Mutex()

    /** After a failure, automatic loads reuse the cache for a while instead of asking TL.net again. */
    private val backoff = FailureBackoff(clock)

    /**
     * Cached events while the cache is fresh enough, otherwise a fetch. If the fetch fails and
     * something is cached, that is returned with [CalendarFeed.refreshError] set; with nothing
     * cached the failure is thrown. [force] (pull-to-refresh) still respects the policy's
     * minimum interval. Shortly after a failure, a load that is not forced answers from the cache
     * (or with the same failure) without a request.
     */
    suspend fun calendar(force: Boolean = false): CalendarFeed = lock.withLock {
        val cached = dao.response(KEY)
        val cachedEvents = cached?.let { runCatching { CalendarParser.parse(it.json) }.getOrNull() }
        if (cached != null && cachedEvents != null &&
            !CachePolicies.CALENDAR.needsRefresh(cached.fetchedAt, null, clock(), null, force)
        ) {
            return@withLock CalendarFeed(cachedEvents, cached.fetchedAt)
        }
        val fallback = { e: RemoteDataException ->
            if (cached != null && cachedEvents != null) CalendarFeed(cachedEvents, cached.fetchedAt, e) else throw e
        }
        backoff.pending(KEY, force)?.let { return@withLock fallback(it) }
        try {
            val body = source.fetch()
            // Parsed before it is stored, so a bad body never replaces a good cache entry.
            val events = CalendarParser.parse(body)
            val now = clock()
            dao.upsertResponse(ResponseCacheEntity(KEY, body, now, null))
            backoff.recordSuccess(KEY)
            CalendarFeed(events, now)
        } catch (e: RemoteDataException) {
            backoff.recordFailure(KEY, e)
            fallback(e)
        }
    }

    private companion object {
        const val KEY = "calendar|tl"
    }
}
