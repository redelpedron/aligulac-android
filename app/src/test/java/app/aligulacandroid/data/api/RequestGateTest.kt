package app.aligulacandroid.data.api

import app.aligulacandroid.domain.RemoteDataException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class RequestGateTest {
    /** Virtual time: sleeping just advances the clock. */
    private class FakeTime {
        var now = 1_000_000L
        val sleeps = mutableListOf<Long>()
        fun gate(minInterval: Long = 1_000, maxWait: Long = 15_000) = RequestGate(
            minIntervalMillis = minInterval,
            maxWaitMillis = maxWait,
            clock = { now },
            sleep = { sleeps += it; now += it },
        )
    }

    @Test
    fun firstRequestRunsImmediately() = runBlocking {
        val time = FakeTime()
        time.gate().withPermit { }
        assertTrue(time.sleeps.isEmpty())
    }

    @Test
    fun requestsAreSpacedByMinInterval() = runBlocking {
        val time = FakeTime()
        val gate = time.gate()
        gate.withPermit { }
        time.now += 300
        gate.withPermit { }
        assertEquals(listOf(700L), time.sleeps)
    }

    @Test
    fun emptyBucketWaitsForReset() = runBlocking {
        val time = FakeTime()
        val gate = time.gate()
        gate.withPermit { gate.recordRateLimit(remaining = 0, resetSeconds = 5) }
        gate.withPermit { }
        assertEquals(listOf(5_000L), time.sleeps)
    }

    @Test
    fun remainingBucketDoesNotBlock() = runBlocking {
        val time = FakeTime()
        val gate = time.gate(minInterval = 0)
        gate.withPermit { gate.recordRateLimit(remaining = 12, resetSeconds = 40) }
        gate.withPermit { }
        assertTrue(time.sleeps.isEmpty())
    }

    @Test
    fun longBackOffFailsFastWithoutRunningTheRequest() = runBlocking {
        val time = FakeTime()
        val gate = time.gate()
        gate.withPermit { gate.recordRetryAfter(60) }
        var ran = false
        try {
            gate.withPermit { ran = true }
            fail("expected RateLimited")
        } catch (e: RemoteDataException.RateLimited) {
            assertEquals(60L, e.retryAfterSeconds)
        }
        assertTrue(!ran)
        assertTrue(time.sleeps.isEmpty())
    }

    @Test
    fun shortBackOffIsWaitedOut() = runBlocking {
        val time = FakeTime()
        val gate = time.gate()
        gate.withPermit { gate.recordRetryAfter(3) }
        gate.withPermit { }
        assertEquals(listOf(3_000L), time.sleeps)
    }
}
