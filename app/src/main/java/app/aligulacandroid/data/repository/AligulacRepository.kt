package app.aligulacandroid.data.repository

import app.aligulacandroid.data.api.AligulacJson
import app.aligulacandroid.data.api.AligulacSource
import app.aligulacandroid.data.api.EarningsPageDto
import app.aligulacandroid.data.api.EventDto
import app.aligulacandroid.data.api.EventListDto
import app.aligulacandroid.data.api.HallOfFameDto
import app.aligulacandroid.data.api.PeakRecordsDto
import app.aligulacandroid.data.api.PeriodDto
import app.aligulacandroid.data.api.RatingDto
import app.aligulacandroid.data.api.RatingTrajectoriesDto
import app.aligulacandroid.data.api.TransfersDto
import app.aligulacandroid.data.api.GroupPredictionDto
import app.aligulacandroid.data.api.MatchDto
import app.aligulacandroid.data.api.Page
import app.aligulacandroid.data.api.ResultsByDateDto
import app.aligulacandroid.data.api.HeadToHeadDto
import app.aligulacandroid.data.api.MatchPredictionDto
import app.aligulacandroid.data.api.SearchResultDto
import app.aligulacandroid.data.api.toQueryValue
import app.aligulacandroid.data.api.wire
import app.aligulacandroid.data.cache.CachePolicies
import app.aligulacandroid.data.cache.CachePolicy
import app.aligulacandroid.data.cache.FailureBackoff
import app.aligulacandroid.data.cache.SingleFlight
import app.aligulacandroid.data.db.CacheDao
import app.aligulacandroid.data.db.CacheEntryEntity
import app.aligulacandroid.data.db.ResponseCacheEntity
import app.aligulacandroid.domain.DayResults
import app.aligulacandroid.domain.EarningsPage
import app.aligulacandroid.domain.HallOfFameEntry
import app.aligulacandroid.domain.PeakRecords
import app.aligulacandroid.domain.PeriodPage
import app.aligulacandroid.domain.RatingPoint
import app.aligulacandroid.domain.RatingTrajectory
import app.aligulacandroid.domain.Transfer
import app.aligulacandroid.domain.EnteredResult
import app.aligulacandroid.domain.Event
import app.aligulacandroid.domain.GroupPrediction
import app.aligulacandroid.domain.HeadToHead
import app.aligulacandroid.domain.Match
import app.aligulacandroid.domain.MatchPage
import app.aligulacandroid.domain.MatchPrediction
import app.aligulacandroid.domain.PageCursor
import app.aligulacandroid.domain.Period
import app.aligulacandroid.domain.Player
import app.aligulacandroid.domain.PredictionFormat
import app.aligulacandroid.domain.RankingEntry
import app.aligulacandroid.domain.RemoteDataException
import app.aligulacandroid.domain.SearchResults
import app.aligulacandroid.domain.Team
import app.aligulacandroid.domain.TeamMember
import app.aligulacandroid.domain.TeamSort
import app.aligulacandroid.domain.TeamStanding
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * A rankings list filter; null means "all". [matchup] is overall, vp, vt or vz; [country] an
 * ISO 3166 alpha-2 code; [period] a past period, or null for the current list.
 */
data class RankingFilter(
    val race: String? = null,
    val country: String? = null,
    val matchup: String? = null,
    val period: Int? = null,
) {
    val key: String = "r=${race.orEmpty()};c=${country.orEmpty()};m=${matchup ?: "overall"}" +
        (period?.let { ";p=$it" } ?: "")
}

sealed interface RefreshResult {
    /** Cache was fresh; no request made. */
    data object Fresh : RefreshResult

    data object Updated : RefreshResult

    /** The request failed; [hasCachedData] says whether older data is still on screen. */
    data class Failed(val error: RemoteDataException, val hasCachedData: Boolean) : RefreshResult
}

/** Whether the data this refresh was for is in the cache now, fresh or stale. */
val RefreshResult.hasData: Boolean
    get() = when (this) {
        is RefreshResult.Failed -> hasCachedData
        else -> true
    }

/**
 * Room is the single source of truth: screens observe the `observe*` flows and call `refresh*`
 * to ask for newer data, which only reaches the network when [CachePolicies] say so.
 */
class AligulacRepository(
    private val source: AligulacSource,
    private val dao: CacheDao,
    scope: CoroutineScope,
    private val json: Json = AligulacJson,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: ZoneId = ZoneId.systemDefault(),
) {
    private val flights = SingleFlight<String>(scope)

    /** Keeps a failing endpoint from being retried on every screen open; see [FailureBackoff]. */
    private val backoff = FailureBackoff(clock)

    // --- Observing ---

    fun observeLatestPeriod(): Flow<Period?> = dao.observeLatestPeriod().map { it?.toDomain() }

    fun observeRankings(filter: RankingFilter): Flow<List<RankingEntry>> =
        dao.observeRankings(filter.key).map { rows -> rows.map { it.toDomain() } }

    /** How many players the whole list has on the server; known once its first page is cached. */
    fun observeRankingsTotal(filter: RankingFilter): Flow<Int?> = dao.observeEntry(rankingsKey(filter, 0)).map { it?.total }

    fun observePlayer(id: Int): Flow<Player?> = dao.observePlayer(id).map { it?.toDomain() }

    fun observePlayers(ids: List<Int>): Flow<List<Player>> = dao.observePlayers(ids).map { rows -> rows.map { it.toDomain() } }

    fun observePlayerMatches(id: Int, limit: Int): Flow<List<Match>> =
        dao.observePlayerMatches(id, limit).map { rows -> rows.map { it.toDomain() } }

    /** How many matches the player has in all; known once the first page of matches is cached. */
    fun observePlayerMatchesTotal(id: Int): Flow<Int?> = dao.observeEntry(playerMatchesKey(id, 0)).map { it?.total }

    fun observeTeamRankings(sort: TeamSort): Flow<List<TeamStanding>> =
        dao.observeTeamRankings(sort.name).map { rows -> rows.map { it.toDomain() } }

    fun observeTeamRankingsTotal(sort: TeamSort): Flow<Int?> = dao.observeEntry(teamRankingsKey(sort, 0)).map { it?.total }

    fun observeTeam(id: Int): Flow<Team?> = dao.observeTeam(id).map { it?.toDomain() }

    fun observeTeamMembers(id: Int): Flow<List<TeamMember>> = dao.observeTeamMembers(id).map { rows -> rows.map { it.toDomain() } }

    // --- Refreshing ---

    suspend fun refreshLatestPeriod(force: Boolean = false): RefreshResult = flights.run(LATEST_PERIOD_KEY) {
        val entry = dao.entry(LATEST_PERIOD_KEY)
        if (!CachePolicies.LATEST_PERIOD.isStale(entry, currentGeneration = null, force)) {
            return@run RefreshResult.Fresh
        }
        attempt(LATEST_PERIOD_KEY, force, hasCachedData = entry != null) {
            val period = source.latestPeriod()
            val time = now()
            dao.storePeriod(period.toEntity(time), CacheEntryEntity(LATEST_PERIOD_KEY, time, period.generation(), null))
        }
    }

    suspend fun refreshRankings(filter: RankingFilter, page: Int = 0, force: Boolean = false): RefreshResult {
        require(page >= 0) { "page must be >= 0" }
        val key = rankingsKey(filter, page)
        return flights.run(key) {
            // A past period's list never changes, so it isn't tied to the rating generation.
            val generation = if (filter.period != null) "period:${filter.period}" else currentGeneration()
            val entry = dao.entry(key)
            val policy = if (filter.period != null) CachePolicies.PAST_RANKINGS else CachePolicies.RANKINGS
            if (!policy.isStale(entry, generation, force)) return@run RefreshResult.Fresh

            attempt(key, force, hasCachedData = entry != null) {
                val offset = page * AligulacSource.RANKINGS_PAGE_SIZE
                val dto = source.rankings(
                    period = filter.period,
                    race = filter.race,
                    country = filter.country,
                    matchup = filter.matchup,
                    limit = AligulacSource.RANKINGS_PAGE_SIZE,
                    offset = offset,
                )
                val time = now()
                // The response names its own period, which is the most precise generation we have.
                dto.period?.let { dao.upsertPeriod(it.toEntity(time)) }
                val pageGeneration = if (filter.period != null) generation else dto.period?.generation() ?: generation
                val firstPage = if (page == 0) entry else dao.entry(rankingsKey(filter, 0))

                dao.upsertPlayerIdentities(dto.data.map { it.player.toIdentityEntity() })
                dao.replaceRankingPage(
                    filterKey = filter.key,
                    from = offset,
                    to = offset + AligulacSource.RANKINGS_PAGE_SIZE,
                    rows = dto.data.mapIndexed { i, row -> row.toEntity(filter.key, offset + i) },
                    entry = CacheEntryEntity(key, time, pageGeneration, dto.page.total),
                    entryPrefix = rankingsPrefix(filter),
                    discardOtherPages = firstPage?.generation != pageGeneration,
                )
            }
        }
    }

    suspend fun refreshPlayer(id: Int, force: Boolean = false): RefreshResult {
        val key = "player|$id"
        return flights.run(key) {
            val generation = currentGeneration()
            val entry = dao.entry(key)
            if (!CachePolicies.PLAYER.isStale(entry, generation, force)) return@run RefreshResult.Fresh

            attempt(key, force, hasCachedData = entry != null) {
                val dto = source.player(id)
                val time = now()
                dao.storePlayerDetail(dto.toEntity(time), CacheEntryEntity(key, time, generation, null))
            }
        }
    }

    suspend fun refreshPlayerMatches(id: Int, page: Int = 0, force: Boolean = false): RefreshResult {
        require(page >= 0) { "page must be >= 0" }
        val key = playerMatchesKey(id, page)
        return flights.run(key) {
            val generation = currentGeneration()
            val entry = dao.entry(key)
            if (!CachePolicies.PLAYER_MATCHES.isStale(entry, generation, force)) return@run RefreshResult.Fresh

            attempt(key, force, hasCachedData = entry != null) {
                val dto = source.playerMatches(
                    id,
                    limit = AligulacSource.DEFAULT_PAGE_SIZE,
                    offset = page * AligulacSource.DEFAULT_PAGE_SIZE,
                )
                val time = now()
                val players = dto.data.flatMap { listOf(it.pla, it.plb) }.distinctBy { it.id }
                dao.storeMatches(
                    matches = dto.data.map { it.toEntity(time) },
                    players = players.map { it.toIdentityEntity() },
                    entry = CacheEntryEntity(key, time, generation, dto.page.total),
                )
            }
        }
    }

    /**
     * One page of the team list in [sort] order. Inactive teams are stored too (the server has no
     * active-only filter we can rely on), so page offsets stay aligned; screens hide them.
     */
    suspend fun refreshTeamRankings(sort: TeamSort, page: Int = 0, force: Boolean = false): RefreshResult {
        require(page >= 0) { "page must be >= 0" }
        val key = teamRankingsKey(sort, page)
        return flights.run(key) {
            val generation = currentGeneration()
            val entry = dao.entry(key)
            if (!CachePolicies.TEAM_RANKINGS.isStale(entry, generation, force)) return@run RefreshResult.Fresh

            attempt(key, force, hasCachedData = entry != null) {
                val offset = page * AligulacSource.DEFAULT_PAGE_SIZE
                val dto = source.teams(sort, limit = AligulacSource.DEFAULT_PAGE_SIZE, offset = offset)
                val firstPage = if (page == 0) entry else dao.entry(teamRankingsKey(sort, 0))
                dao.replaceTeamRankingPage(
                    sortKey = sort.name,
                    from = offset,
                    to = offset + AligulacSource.DEFAULT_PAGE_SIZE,
                    rows = dto.data.mapIndexed { i, team -> team.toRankingEntity(sort.name, offset + i) },
                    entry = CacheEntryEntity(key, now(), generation, dto.page.total),
                    entryPrefix = teamRankingsPrefix(sort),
                    discardOtherPages = firstPage?.generation != generation,
                )
            }
        }
    }

    /** Team detail with its current roster. */
    suspend fun refreshTeam(id: Int, force: Boolean = false): RefreshResult {
        val key = "team|$id"
        return flights.run(key) {
            val entry = dao.entry(key)
            if (!CachePolicies.TEAM.isStale(entry, currentGeneration = null, force)) return@run RefreshResult.Fresh

            attempt(key, force, hasCachedData = entry != null) {
                val dto = source.team(id)
                val time = now()
                val members = dto.currentPlayers + dto.currentNonPlayers
                dao.storeTeam(
                    team = dto.toEntity(time),
                    members = members.map { it.toEntity(id) }.distinctBy { it.playerId },
                    players = members.map { it.toIdentityEntity() }.distinctBy { it.id },
                    entry = CacheEntryEntity(key, time, null, null),
                )
            }
        }
    }

    // --- Whole-response lookups ---

    /** Cached for a day per normalised query. Falls back to a stale result when offline. */
    suspend fun search(query: String): SearchResults {
        val normalized = query.trim().lowercase()
        require(normalized.isNotEmpty()) { "query must not be blank" }
        val key = "search|$normalized"
        return flights.run(key) {
            cachedResponse(key, CachePolicies.SEARCH, SearchResultDto.serializer(), generation = null) {
                source.search(normalized)
            }
        }.toDomain()
    }

    /** Cached per rating generation, so a prediction is recomputed only when ratings move. */
    suspend fun predictMatch(playerA: Int, playerB: Int, bestOf: Int): MatchPrediction {
        require(bestOf > 0 && bestOf % 2 == 1) { "bestOf must be a positive odd number, was $bestOf" }
        val key = "predict-match|$playerA|$playerB|$bestOf"
        return flights.run(key) {
            val generation = currentGeneration()
            cachedResponse(key, CachePolicies.PREDICTION, MatchPredictionDto.serializer(), generation) {
                source.predictMatch(playerA, playerB, bestOf)
            }
        }.toDomain()
    }

    /**
     * Head-to-head record and the 50 most recent meetings, cached like a player's match list.
     * Throws [RemoteDataException] only when nothing is cached to fall back on.
     */
    suspend fun headToHead(
        playerA: Int,
        playerB: Int,
        after: PageCursor? = null,
        force: Boolean = false,
    ): HeadToHead {
        val query = after?.query.orEmpty()
        val key = "h2h|$playerA|$playerB" + pageSuffix(query)
        return flights.run(key) {
            val generation = currentGeneration()
            cachedResponse(key, CachePolicies.PLAYER_MATCHES, HeadToHeadDto.serializer(), generation, force) {
                source.headToHead(playerA, playerB, limit = AligulacSource.DEFAULT_PAGE_SIZE, after = query)
            }
        }.toDomain()
    }

    /** Group/bracket simulation, cached per line-up and rating generation like match predictions. */
    suspend fun predictGroup(
        format: PredictionFormat,
        players: List<Int>,
        bestOf: Int,
        results: List<EnteredResult> = emptyList(),
    ): GroupPrediction {
        require(bestOf > 0 && bestOf % 2 == 1) { "bestOf must be a positive odd number, was $bestOf" }
        val key = "predict-${format.wire}|${players.joinToString(",")}|$bestOf|${results.toQueryValue().orEmpty()}"
        return flights.run(key) {
            val generation = currentGeneration()
            cachedResponse(key, CachePolicies.PREDICTION, GroupPredictionDto.serializer(), generation) {
                source.predictGroup(format, players, bestOf, results)
            }
        }.toDomain()
    }

    /** The device's current date, from the same clock the cache uses. */
    fun today(): LocalDate = Instant.ofEpochMilli(now()).atZone(zone).toLocalDate()

    /** A day's results; recent days are rechecked every 30 minutes, older ones kept for a month. */
    suspend fun results(date: LocalDate, force: Boolean = false): DayResults {
        val key = "results|$date"
        val policy = if (date.isBefore(today().minusDays(1))) CachePolicies.RESULTS_ARCHIVE else CachePolicies.RESULTS_RECENT
        return flights.run(key) {
            cachedResponse(key, policy, ResultsByDateDto.serializer(), generation = null, force = force) {
                source.resultsByDate(date.toString())
            }
        }.toDomain()
    }

    suspend fun event(id: Int, force: Boolean = false): Event {
        val key = "event|$id"
        return flights.run(key) {
            cachedResponse(key, CachePolicies.EVENT, EventDto.serializer(), generation = null, force = force) {
                source.event(id)
            }
        }.toDomain()
    }

    /** 50 matches from the event's subtree, newest first; [after] continues from a previous page. */
    suspend fun eventMatches(id: Int, after: PageCursor? = null, force: Boolean = false): MatchPage {
        val query = after?.query.orEmpty()
        val key = "event-matches|$id" + pageSuffix(query)
        return flights.run(key) {
            cachedResponse(
                key, CachePolicies.EVENT, Page.serializer(MatchDto.serializer()), generation = null, force = force,
            ) {
                source.eventMatches(id, limit = AligulacSource.DEFAULT_PAGE_SIZE, after = query)
            }
        }.toDomain()
    }

    /**
     * A player's whole rating history, oldest first. The server pages it 200 periods at a time, so
     * a long career costs two or three requests; the result is kept until ratings move.
     */
    suspend fun ratingHistory(playerId: Int, force: Boolean = false): List<RatingPoint> {
        val key = "rating-history|$playerId"
        return flights.run(key) {
            val generation = currentGeneration()
            cachedResponse(key, CachePolicies.PLAYER, ListSerializer(RatingDto.serializer()), generation, force) {
                val all = mutableListOf<RatingDto>()
                var offset = 0
                repeat(MAX_HISTORY_PAGES) {
                    val page = source.ratingHistory(playerId, limit = AligulacSource.MAX_PAGE_SIZE, offset = offset)
                    all += page.data
                    val meta = page.page ?: return@cachedResponse all
                    offset = nextOffset(meta.offset, page.data.size, meta.total, meta.next) ?: return@cachedResponse all
                }
                all
            }
        }.toRatingPoints()
    }

    /**
     * One page of the period list, newest first. The first page holds the period still being
     * played, so it's rechecked when ratings move; later pages only once a day.
     */
    suspend fun periods(offset: Int = 0, force: Boolean = false): PeriodPage {
        val key = "periods|$offset"
        return flights.run(key) {
            val generation = if (offset == 0) currentGeneration() else null
            cachedResponse(key, CachePolicies.PERIODS, Page.serializer(PeriodDto.serializer()), generation, force) {
                source.periods(limit = AligulacSource.DEFAULT_PAGE_SIZE, offset = offset)
            }
        }.toPeriodPage()
    }

    /** The events directly below [id] in Aligulac's event tree. */
    suspend fun eventChildren(id: Int, force: Boolean = false): List<Event> {
        val key = "event-children|$id"
        return flights.run(key) {
            cachedResponse(key, CachePolicies.EVENT, EventListDto.serializer(), generation = null, force = force) {
                source.eventChildren(id)
            }
        }.data.map { it.toDomain() }
    }

    suspend fun hallOfFame(force: Boolean = false): List<HallOfFameEntry> {
        val key = "records|hof"
        return flights.run(key) {
            cachedResponse(key, CachePolicies.RECORDS, HallOfFameDto.serializer(), generation = null, force = force) {
                source.hallOfFame()
            }
        }.toDomain()
    }

    suspend fun peakRecords(force: Boolean = false): PeakRecords {
        val key = "records|race"
        return flights.run(key) {
            cachedResponse(key, CachePolicies.RECORDS, PeakRecordsDto.serializer(), generation = null, force = force) {
                source.peakRecords()
            }
        }.toDomain()
    }

    suspend fun ratingTrajectories(force: Boolean = false): List<RatingTrajectory> {
        val key = "records|history"
        return flights.run(key) {
            cachedResponse(key, CachePolicies.RECORDS, RatingTrajectoriesDto.serializer(), generation = null, force = force) {
                source.ratingTrajectories()
            }
        }.toDomain()
    }

    /** One page of the prize money list; [year] null for all time. */
    suspend fun earnings(year: Int?, offset: Int = 0, force: Boolean = false): EarningsPage {
        val key = "earnings|${year ?: "all"}|$offset"
        return flights.run(key) {
            cachedResponse(key, CachePolicies.EARNINGS, EarningsPageDto.serializer(), generation = null, force = force) {
                source.earningsRanking(year, limit = AligulacSource.DEFAULT_PAGE_SIZE, offset = offset)
            }
        }.toDomain()
    }

    suspend fun transfers(force: Boolean = false): List<Transfer> {
        val key = "transfers"
        return flights.run(key) {
            cachedResponse(key, CachePolicies.TEAM, TransfersDto.serializer(), generation = null, force = force) {
                source.transfers()
            }
        }.toDomain()
    }

    // --- Internals ---

    private fun now(): Long = clock()

    /** Brings the latest period up to date if its own policy allows, then reads the stored one. */
    private suspend fun currentGeneration(): String? {
        refreshLatestPeriod() // failures are fine: the stored period (if any) still answers
        return dao.latestPeriod()?.generation()
    }

    private fun CachePolicy.isStale(entry: CacheEntryEntity?, currentGeneration: String?, force: Boolean = false) =
        needsRefresh(entry?.fetchedAt, entry?.generation, now(), currentGeneration, force)

    /**
     * Runs one fetch for [key] unless it failed moments ago, in which case the earlier failure is
     * reported again without touching the network.
     */
    private suspend fun attempt(
        key: String,
        force: Boolean,
        hasCachedData: Boolean,
        block: suspend () -> Unit,
    ): RefreshResult {
        backoff.pending(key, force)?.let { return RefreshResult.Failed(it, hasCachedData) }
        return try {
            block()
            backoff.recordSuccess(key)
            RefreshResult.Updated
        } catch (e: RemoteDataException) {
            backoff.recordFailure(key, e)
            RefreshResult.Failed(e, hasCachedData)
        }
    }

    private suspend fun <T> cachedResponse(
        key: String,
        policy: CachePolicy,
        serializer: KSerializer<T>,
        generation: String?,
        force: Boolean = false,
        fetch: suspend () -> T,
    ): T {
        val cached = dao.response(key)
        val cachedValue = cached?.let { runCatching { json.decodeFromString(serializer, it.json) }.getOrNull() }
        if (cachedValue != null &&
            !policy.needsRefresh(cached.fetchedAt, cached.generation, now(), generation, force)
        ) {
            return cachedValue
        }
        backoff.pending(key, force)?.let { return cachedValue ?: throw it }
        return try {
            val fresh = fetch()
            dao.upsertResponse(ResponseCacheEntity(key, json.encodeToString(serializer, fresh), now(), generation))
            backoff.recordSuccess(key)
            fresh
        } catch (e: RemoteDataException) {
            backoff.recordFailure(key, e)
            cachedValue ?: throw e
        }
    }

    private companion object {
        const val LATEST_PERIOD_KEY = "periods/latest"

        /** Stops a server that keeps sending next links from paging forever (200 × 10 periods is 77 years). */
        const val MAX_HISTORY_PAGES = 10

        fun rankingsPrefix(filter: RankingFilter) = "rankings|${filter.key}|"

        fun rankingsKey(filter: RankingFilter, page: Int) = rankingsPrefix(filter) + page

        fun playerMatchesKey(id: Int, page: Int) = "player-matches|$id|$page"

        /** Stable cache-key suffix for a follow-up page (sorted, so parameter order doesn't matter). */
        fun pageSuffix(after: Map<String, String>) =
            if (after.isEmpty()) "" else "|" + after.toSortedMap().entries.joinToString("&") { "${it.key}=${it.value}" }

        fun teamRankingsPrefix(sort: TeamSort) = "teams|${sort.name}|"

        fun teamRankingsKey(sort: TeamSort, page: Int) = teamRankingsPrefix(sort) + page
    }
}
