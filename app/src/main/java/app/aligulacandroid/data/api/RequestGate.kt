package app.aligulacandroid.data.api

import app.aligulacandroid.domain.RemoteDataException
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Keeps the app polite to the free API: one request at a time, at least [minIntervalMillis]
 * between request starts, and no requests while the server has told us to back off.
 *
 * A back-off longer than [maxWaitMillis] fails fast with [RemoteDataException.RateLimited]
 * instead of stalling the UI; callers fall back to cached data.
 */
class RequestGate(
    private val minIntervalMillis: Long = 1_000,
    private val maxWaitMillis: Long = 15_000,
    private val clock: () -> Long = { System.nanoTime() / 1_000_000 },
    private val sleep: suspend (Long) -> Unit = { delay(it) },
) {
    private val mutex = Mutex()

    // Only touched while holding [mutex] (record* are called from inside withPermit blocks).
    private var lastStart: Long? = null
    private var blockedUntil: Long? = null

    suspend fun <T> withPermit(block: suspend () -> T): T = mutex.withLock {
        val now = clock()
        val blockWait = blockedUntil?.let { it - now } ?: 0L
        if (blockWait > maxWaitMillis) {
            throw RemoteDataException.RateLimited(ceilSeconds(blockWait))
        }
        val spacingWait = lastStart?.let { it + minIntervalMillis - now } ?: 0L
        val wait = maxOf(blockWait, spacingWait)
        if (wait > 0) sleep(wait)
        lastStart = clock()
        block()
    }

    /** From RateLimit-Remaining / RateLimit-Reset: pause until the window resets when the bucket is empty. */
    internal fun recordRateLimit(remaining: Int?, resetSeconds: Long?) {
        if (remaining != null && remaining <= 0 && resetSeconds != null) {
            blockUntil(clock() + resetSeconds * 1_000)
        }
    }

    /** From a 429's Retry-After. */
    internal fun recordRetryAfter(seconds: Long) {
        blockUntil(clock() + seconds * 1_000)
    }

    private fun blockUntil(time: Long) {
        blockedUntil = maxOf(blockedUntil ?: time, time)
    }

    private fun ceilSeconds(millis: Long): Long = (millis + 999) / 1_000
}
