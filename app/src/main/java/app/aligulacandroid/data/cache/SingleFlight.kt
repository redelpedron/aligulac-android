package app.aligulacandroid.data.cache

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async

/**
 * Collapses concurrent calls with the same key into one execution; every caller gets its result.
 *
 * The work runs in [scope] (use a SupervisorJob scope), so a caller leaving the screen doesn't
 * cancel a fetch that others are waiting on, and the cache still gets filled.
 */
class SingleFlight<K : Any>(private val scope: CoroutineScope) {
    // Guards itself. Every critical section is one map lookup or removal and never suspends.
    private val inFlight = HashMap<K, Deferred<Any?>>()

    @Suppress("UNCHECKED_CAST")
    suspend fun <T> run(key: K, block: suspend () -> T): T {
        val deferred = synchronized(inFlight) {
            inFlight.getOrPut(key) {
                scope.async(start = CoroutineStart.LAZY) { block() }.also { created ->
                    // The slot is freed when the work ends, not when a caller leaves. A caller
                    // cancelled mid-flight must not let the next caller start a duplicate request
                    // while others are still waiting on this one.
                    created.invokeOnCompletion { release(key, created) }
                }
            }
        }
        try {
            return deferred.await() as T
        } finally {
            // Once the work is done, also free the slot here, so a caller that resumes after
            // completion can never find the old result still registered, whichever of the two
            // ran first. A caller cancelled while the work is still running leaves it alone.
            if (deferred.isCompleted) release(key, deferred)
        }
    }

    private fun release(key: K, deferred: Deferred<*>) {
        synchronized(inFlight) { if (inFlight[key] === deferred) inFlight.remove(key) }
    }
}
