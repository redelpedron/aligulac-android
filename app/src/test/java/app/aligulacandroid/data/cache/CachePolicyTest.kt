package app.aligulacandroid.data.cache

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CachePolicyTest {
    private val hour = CachePolicy.HOUR
    private val bound = CachePolicy(maxAgeMillis = 6 * hour, generationBound = true)
    private val unbound = CachePolicy(maxAgeMillis = 6 * hour, generationBound = false)
    private val now = 1_000_000_000L

    @Test
    fun nothingCachedNeedsRefresh() {
        assertTrue(bound.needsRefresh(null, null, now, "g1"))
    }

    @Test
    fun youngSameGenerationIsFresh() {
        assertFalse(bound.needsRefresh(now - hour, "g1", now, "g1"))
    }

    @Test
    fun olderThanMaxAgeIsStale() {
        assertTrue(bound.needsRefresh(now - 6 * hour, "g1", now, "g1"))
    }

    @Test
    fun generationChangeMakesBoundDataStale() {
        assertTrue(bound.needsRefresh(now - hour, "g1", now, "g2"))
    }

    @Test
    fun generationChangeIgnoredForUnboundData() {
        assertFalse(unbound.needsRefresh(now - hour, "g1", now, "g2"))
    }

    @Test
    fun unknownCurrentGenerationFallsBackToAge() {
        assertFalse(bound.needsRefresh(now - hour, "g1", now, null))
    }

    @Test
    fun forceIsHeldOffByMinimumInterval() {
        assertFalse(bound.needsRefresh(now - 30_000, "g1", now, "g1", force = true))
        assertTrue(bound.needsRefresh(now - 61_000, "g1", now, "g1", force = true))
    }

    @Test
    fun minimumIntervalAlsoHoldsOffGenerationChanges() {
        assertFalse(bound.needsRefresh(now - 10_000, "g1", now, "g2"))
    }

    @Test
    fun timestampInTheFutureIsNotTrusted() {
        assertTrue(bound.needsRefresh(now + hour, "g1", now, "g1"))
    }
}
