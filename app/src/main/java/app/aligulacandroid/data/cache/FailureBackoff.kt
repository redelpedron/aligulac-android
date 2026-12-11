package app.aligulacandroid.data.cache

import app.aligulacandroid.domain.RemoteDataException

/**
 * Remembers which fetches failed recently, so a failing endpoint is not asked again on every
 * screen open, tab switch or scroll. After the n-th failure in a row a key waits
 * [baseMillis] × 2^(n-1), capped at [maxMillis], or longer when the server named a Retry-After.
 * A success clears the key.
 *
 * Only automatic fetches wait. A pull-to-refresh ([pending] with force) always goes through:
 * the user asked, and the request gate still spaces it from other calls.
 *
 * Kept in memory on purpose: a cold start is allowed one fresh try.
 */
class FailureBackoff(
    private val clock: () -> Long,
    private val baseMillis: Long = 5_000,
    private val maxMillis: Long = 5 * CachePolicy.MINUTE,
) {
    private class Failure(val count: Int, val failedAt: Long, val retryAt: Long, val error: RemoteDataException)

    // Guards itself; every critical section is a map lookup or write and never suspends.
    private val failures = HashMap<String, Failure>()

    /** The last error for [key] while it is still waiting, else null (go ahead and fetch). */
    fun pending(key: String, force: Boolean = false): RemoteDataException? {
        if (force) return null
        val failure = synchronized(failures) { failures[key] } ?: return null
        val now = clock()
        // A clock that moved backwards must not hold a key forever.
        if (now < failure.failedAt || now >= failure.retryAt) return null
        return failure.error
    }

    fun recordFailure(key: String, error: RemoteDataException) {
        val now = clock()
        synchronized(failures) {
            val count = (failures[key]?.count ?: 0) + 1
            val exponential = baseMillis shl minOf(count - 1, MAX_SHIFT)
            var wait = minOf(exponential, maxMillis)
            if (error is RemoteDataException.RateLimited) {
                wait = maxOf(wait, error.retryAfterSeconds * 1_000)
            }
            failures[key] = Failure(count, now, now + wait, error)
        }
    }

    fun recordSuccess(key: String) {
        synchronized(failures) { failures.remove(key) }
    }

    private companion object {
        /** 5 s << 6 is already past the 5-minute cap; stops the shift from overflowing. */
        const val MAX_SHIFT = 6
    }
}
