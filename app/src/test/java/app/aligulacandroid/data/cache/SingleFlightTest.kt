package app.aligulacandroid.data.cache

import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class SingleFlightTest {
    private val scope = CoroutineScope(SupervisorJob())

    @Test
    fun concurrentCallsWithSameKeyRunOnce() = runBlocking {
        val flight = SingleFlight<String>(scope)
        val runs = AtomicInteger()
        val release = CompletableDeferred<Unit>()

        val callers = List(5) {
            async {
                flight.run("k") {
                    runs.incrementAndGet()
                    release.await()
                    42
                }
            }
        }
        repeat(10) { yield() }
        release.complete(Unit)

        assertEquals(List(5) { 42 }, callers.awaitAll())
        assertEquals(1, runs.get())
    }

    @Test
    fun aCallerLeavingDoesNotLetAnotherRunStartWhileTheWorkIsStillGoing() = runBlocking {
        val flight = SingleFlight<String>(scope)
        val runs = AtomicInteger()
        val release = CompletableDeferred<Unit>()
        val work: suspend () -> Int = {
            runs.incrementAndGet()
            release.await()
            42
        }

        val first = async { flight.run("k", work) }
        val second = async { flight.run("k", work) }
        repeat(10) { yield() }
        first.cancelAndJoin() // e.g. the screen that asked has gone; the second caller still waits
        val third = async { flight.run("k", work) }
        repeat(10) { yield() }
        release.complete(Unit)

        assertEquals(listOf(42, 42), listOf(second.await(), third.await()))
        assertEquals(1, runs.get())
    }

    @Test
    fun differentKeysRunSeparately() = runBlocking {
        val flight = SingleFlight<String>(scope)
        val runs = AtomicInteger()

        val a = async { flight.run("a") { runs.incrementAndGet(); "a" } }
        val b = async { flight.run("b") { runs.incrementAndGet(); "b" } }

        assertEquals(listOf("a", "b"), listOf(a.await(), b.await()))
        assertEquals(2, runs.get())
    }

    @Test
    fun laterCallRunsAgainAfterCompletion() = runBlocking {
        val flight = SingleFlight<String>(scope)
        val runs = AtomicInteger()

        flight.run("k") { runs.incrementAndGet() }
        flight.run("k") { runs.incrementAndGet() }

        assertEquals(2, runs.get())
    }

    @Test
    fun failureReachesCallerAndNextCallRetries() = runBlocking {
        val flight = SingleFlight<String>(scope)
        try {
            flight.run<Int>("k") { throw IllegalStateException("boom") }
            fail("expected failure")
        } catch (e: IllegalStateException) {
            assertEquals("boom", e.message)
        }
        assertEquals(7, flight.run("k") { 7 })
    }
}
