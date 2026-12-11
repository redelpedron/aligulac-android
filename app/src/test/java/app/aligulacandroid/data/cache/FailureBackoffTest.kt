package app.aligulacandroid.data.cache

import app.aligulacandroid.domain.RemoteDataException
import java.io.IOException
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class FailureBackoffTest {
    private var now = 1_800_000_000_000L
    private val backoff = FailureBackoff(clock = { now }, baseMillis = 5_000, maxMillis = 60_000)
    private val network = RemoteDataException.Network(IOException("offline"))

    @Test
    fun aKeyThatNeverFailedMayFetch() {
        assertNull(backoff.pending("k"))
    }

    @Test
    fun waitsAfterAFailureThenAllowsAnotherTry() {
        backoff.recordFailure("k", network)

        now += 4_999
        assertSame(network, backoff.pending("k"))
        now += 1
        assertNull(backoff.pending("k"))
    }

    @Test
    fun waitDoublesWithEachFailureUpToTheCap() {
        repeat(3) { backoff.recordFailure("k", network) } // 5 s, 10 s, then 20 s
        now += 19_999
        assertSame(network, backoff.pending("k"))
        now += 1
        assertNull(backoff.pending("k"))

        repeat(10) { backoff.recordFailure("k", network) }
        now += 59_999
        assertSame(network, backoff.pending("k"))
        now += 1
        assertNull("capped at maxMillis", backoff.pending("k"))
    }

    @Test
    fun successClearsTheKey() {
        repeat(4) { backoff.recordFailure("k", network) }
        backoff.recordSuccess("k")
        assertNull(backoff.pending("k"))

        backoff.recordFailure("k", network)
        now += 5_000
        assertNull("the count starts over after a success", backoff.pending("k"))
    }

    @Test
    fun forceAlwaysGoesThrough() {
        backoff.recordFailure("k", network)
        assertNull(backoff.pending("k", force = true))
    }

    @Test
    fun rateLimitWaitsAtLeastAsLongAsTheServerAsked() {
        val limited = RemoteDataException.RateLimited(retryAfterSeconds = 90)
        backoff.recordFailure("k", limited)

        now += 89_999
        assertSame(limited, backoff.pending("k"))
        now += 1
        assertNull(backoff.pending("k"))
    }

    @Test
    fun keysAreIndependent() {
        backoff.recordFailure("a", network)
        assertNull(backoff.pending("b"))
    }

    @Test
    fun aClockThatMovedBackwardsDoesNotHoldAKey() {
        backoff.recordFailure("k", network)
        now -= 1_000
        assertNull(backoff.pending("k"))
    }
}
