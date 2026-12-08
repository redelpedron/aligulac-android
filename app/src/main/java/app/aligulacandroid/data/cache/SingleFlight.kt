package app.aligulacandroid.data.cache

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Collapses concurrent calls with the same key into one execution; every caller gets its result.
 *
 * The work runs in [scope] (use a SupervisorJob scope), so a caller leaving the screen doesn't
 * cancel a fetch that others are waiting on, and the cache still gets filled.
 */
class SingleFlight<K : Any>(private val scope: CoroutineScope) {
    private val mutex = Mutex()
    private val inFlight = HashMap<K, Deferred<Any?>>()

    @Suppress("UNCHECKED_CAST")
    suspend fun <T> run(key: K, block: suspend () -> T): T {
        val deferred = mutex.withLock {
            inFlight.getOrPut(key) { scope.async(start = CoroutineStart.LAZY) { block() } }
        }
        try {
            return deferred.await() as T
        } finally {
            // NonCancellable so a cancelled caller still clears the slot; otherwise a later
            // caller could be handed this old, completed result.
            withContext(NonCancellable) {
                mutex.withLock { if (inFlight[key] === deferred) inFlight.remove(key) }
            }
        }
    }
}
