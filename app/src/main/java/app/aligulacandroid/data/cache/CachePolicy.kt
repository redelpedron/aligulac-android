package app.aligulacandroid.data.cache

/**
 * When cached data must be refetched.
 *
 * Rating-derived data ([generationBound]) is also stale once the server's rating generation
 * moves on (a new period, or new games in the current one), so most refreshes are skipped
 * entirely while nothing has changed upstream.
 */
data class CachePolicy(
    val maxAgeMillis: Long,
    val generationBound: Boolean,
    /** Floor between fetches of the same data, even for pull-to-refresh. */
    val minRefreshIntervalMillis: Long = MINUTE,
) {
    fun needsRefresh(
        fetchedAt: Long?,
        cachedGeneration: String?,
        now: Long,
        currentGeneration: String?,
        force: Boolean = false,
    ): Boolean {
        if (fetchedAt == null) return true
        val age = now - fetchedAt
        if (age < 0) return true // clock moved backwards; don't trust the timestamp
        if (age < minRefreshIntervalMillis) return false
        if (force) return true
        if (age >= maxAgeMillis) return true
        return generationBound && currentGeneration != null && cachedGeneration != currentGeneration
    }

    companion object {
        const val MINUTE = 60_000L
        const val HOUR = 60 * MINUTE
        const val DAY = 24 * HOUR
    }
}

object CachePolicies {
    /** The cheap call that tells everything else whether ratings changed. */
    val LATEST_PERIOD = CachePolicy(maxAgeMillis = 30 * CachePolicy.MINUTE, generationBound = false)
    val RANKINGS = CachePolicy(maxAgeMillis = CachePolicy.DAY, generationBound = true)
    /** A past period's list is final; a week only guards against corrections. */
    val PAST_RANKINGS = CachePolicy(maxAgeMillis = 7 * CachePolicy.DAY, generationBound = false)
    /** The newest period's game count grows as results come in; older entries are final. */
    val PERIODS = CachePolicy(maxAgeMillis = CachePolicy.DAY, generationBound = true)
    /** All-time records move slowly; the rating-curve list is large, so it's fetched at most daily. */
    val RECORDS = CachePolicy(maxAgeMillis = CachePolicy.DAY, generationBound = false)
    /** Prize money is entered by hand, now and then. */
    val EARNINGS = CachePolicy(maxAgeMillis = CachePolicy.DAY, generationBound = false)
    val PLAYER = CachePolicy(maxAgeMillis = 12 * CachePolicy.HOUR, generationBound = true)
    val PLAYER_MATCHES = CachePolicy(maxAgeMillis = 6 * CachePolicy.HOUR, generationBound = true)
    val SEARCH = CachePolicy(maxAgeMillis = CachePolicy.DAY, generationBound = false)
    val PREDICTION = CachePolicy(maxAgeMillis = 6 * CachePolicy.HOUR, generationBound = true)
    /** Team scores are recomputed with the ratings. */
    val TEAM_RANKINGS = CachePolicy(maxAgeMillis = CachePolicy.DAY, generationBound = true)
    /** Today's and yesterday's results still change as matches are entered. */
    val RESULTS_RECENT = CachePolicy(maxAgeMillis = 30 * CachePolicy.MINUTE, generationBound = false)
    /** Older days rarely change. */
    val RESULTS_ARCHIVE = CachePolicy(maxAgeMillis = 30 * CachePolicy.DAY, generationBound = false)
    val EVENT = CachePolicy(maxAgeMillis = 6 * CachePolicy.HOUR, generationBound = false)
    /** Rosters change with transfers, not with ratings. */
    val TEAM = CachePolicy(maxAgeMillis = 12 * CachePolicy.HOUR, generationBound = false)
    /** Editors add and reschedule events through the day; the feed is small. */
    val CALENDAR = CachePolicy(maxAgeMillis = 15 * CachePolicy.MINUTE, generationBound = false)
}
