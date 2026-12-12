package app.aligulacandroid.data.repository

import app.aligulacandroid.data.api.AligulacSource
import app.aligulacandroid.data.api.EarningsPageDto
import app.aligulacandroid.data.api.EventDto
import app.aligulacandroid.data.api.EventListDto
import app.aligulacandroid.data.api.HallOfFameDto
import app.aligulacandroid.data.api.PeakRecordsDto
import app.aligulacandroid.data.api.RatingHistoryPageDto
import app.aligulacandroid.data.api.RatingTrajectoriesDto
import app.aligulacandroid.data.api.TransfersDto
import app.aligulacandroid.data.api.EventRefDto
import app.aligulacandroid.data.api.GroupPredictionDto
import app.aligulacandroid.data.api.H2HPlayerDto
import app.aligulacandroid.data.api.HeadToHeadDto
import app.aligulacandroid.data.api.MatchDto
import app.aligulacandroid.data.api.MatchPredictionDto
import app.aligulacandroid.data.api.Page
import app.aligulacandroid.data.api.PageMeta
import app.aligulacandroid.data.api.PeriodDto
import app.aligulacandroid.data.api.PlayerDto
import app.aligulacandroid.data.api.PlayerExpand
import app.aligulacandroid.data.api.PlayerLiteDto
import app.aligulacandroid.data.api.PlayerRefDto
import app.aligulacandroid.data.api.RankingRowDto
import app.aligulacandroid.data.api.RankingsPageDto
import app.aligulacandroid.data.api.RatingDto
import app.aligulacandroid.data.api.ResultsByDateDto
import app.aligulacandroid.data.api.SearchPlayerDto
import app.aligulacandroid.data.api.SearchResultDto
import app.aligulacandroid.data.api.TeamDetailDto
import app.aligulacandroid.data.api.TeamDto
import app.aligulacandroid.data.api.TeamMemberDto
import app.aligulacandroid.data.api.TeamMemberPlayerDto
import app.aligulacandroid.data.api.wire
import app.aligulacandroid.data.cache.CachePolicy
import app.aligulacandroid.domain.EnteredResult
import app.aligulacandroid.domain.PageCursor
import app.aligulacandroid.domain.PredictionFormat
import app.aligulacandroid.domain.RemoteDataException
import app.aligulacandroid.domain.TeamSort
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AligulacRepositoryTest {

    /** Scripted API: counts calls, can fail or be held open. */
    private class FakeSource : AligulacSource {
        var numGames = 76
        var failRankings = false
        var failSearch = false
        var rankingsTotal = 100
        var holdRankings: CompletableDeferred<Unit>? = null
        var playerTag = "Serral"
        val latestCalls = AtomicInteger()
        var failLatest = false
        val rankingsCalls = AtomicInteger()
        val searchCalls = AtomicInteger()
        val predictionCalls = AtomicInteger()
        val teamsCalls = AtomicInteger()
        val teamCalls = AtomicInteger()
        val h2hCalls = AtomicInteger()
        var failH2h = false
        val resultsCalls = AtomicInteger()
        val eventCalls = AtomicInteger()
        val groupCalls = AtomicInteger()
        var teamsTotal = 60
        var roster = listOf(485, 5414)

        private fun period() = PeriodDto(id = 437, start = "2026-11-12", end = "2026-11-25", numGames = numGames)

        override suspend fun latestPeriod(): PeriodDto {
            latestCalls.incrementAndGet()
            if (failLatest) throw RemoteDataException.Http(503, null)
            return period()
        }

        override suspend fun rankings(
            period: Int?, race: String?, country: String?, matchup: String?, limit: Int, offset: Int,
        ): RankingsPageDto {
            rankingsCalls.incrementAndGet()
            holdRankings?.await()
            if (failRankings) throw RemoteDataException.RateLimited(30)
            val rows = (offset until minOf(offset + limit, rankingsTotal)).map { i ->
                RankingRowDto(
                    rank = i + 1,
                    player = PlayerLiteDto(id = 1000 + i, tag = "P$i", race = "Z", country = "FI"),
                    rating = RatingDto(period = 437, rating = 2.0 - i * 0.01, dev = 0.1, displayRating = 3000 - i * 10),
                )
            }
            return RankingsPageDto(rows, PageMeta(limit, offset, rankingsTotal), period())
        }

        override suspend fun players(
            query: String?, race: String?, country: String?, limit: Int, offset: Int,
        ): Page<PlayerDto> = error("not used")

        override suspend fun player(id: Int, expand: Set<PlayerExpand>): PlayerDto = PlayerDto(
            id = id,
            tag = playerTag,
            race = "Z",
            country = "FI",
            name = "Joona Sotala",
            currentRating = RatingDto(period = 437, rating = 2.79, dev = 0.13),
            totalEarnings = 1_000_000,
        )

        override suspend fun playerMatches(id: Int, limit: Int, offset: Int): Page<MatchDto> {
            val match = MatchDto(
                id = 499557, date = "2026-10-16", period = 435,
                pla = PlayerLiteDto(id, "SerraL", "Z", "FI"),
                plb = PlayerLiteDto(19468, "Percival", "T", "KR"),
                sca = 3, scb = 0, rca = "Z", rcb = "T", bestof = 5,
                eventobj = EventRefDto(159753, "Basilisk Big Brain Bouts #130 Match 3"),
            )
            return Page(listOf(match), PageMeta(limit, offset, 1))
        }

        override suspend fun search(query: String, limit: Int?): SearchResultDto {
            searchCalls.incrementAndGet()
            if (failSearch) throw RemoteDataException.RateLimited(30)
            return SearchResultDto(query = query, players = listOf(SearchPlayerDto(485, "Serral", "Z", "FI")))
        }

        val h2hPages = mutableListOf<Map<String, String>>()

        override suspend fun headToHead(playerA: Int, playerB: Int, limit: Int, after: Map<String, String>): HeadToHeadDto {
            h2hPages += after
            h2hCalls.incrementAndGet()
            if (failH2h) throw RemoteDataException.RateLimited(30)
            return HeadToHeadDto(
                data = emptyList(),
                page = PageMeta(limit, after["offset"]?.toInt() ?: 0, 37),
                playerA = H2HPlayerDto(playerA, "Maru", "T"),
                playerB = H2HPlayerDto(playerB, "Serral", "Z"),
            )
        }

        override suspend fun resultsByDate(date: String): ResultsByDateDto {
            resultsCalls.incrementAndGet()
            return ResultsByDateDto(date = date)
        }

        override suspend fun event(id: Int): EventDto {
            eventCalls.incrementAndGet()
            return EventDto(id = id, fullname = "Event $id")
        }

        override suspend fun eventMatches(id: Int, limit: Int, after: Map<String, String>): Page<MatchDto> =
            Page(emptyList(), PageMeta(limit, 0, 0))

        val groupResults = mutableListOf<List<EnteredResult>>()

        override suspend fun predictGroup(
            format: PredictionFormat,
            players: List<Int>,
            bestOf: Int,
            results: List<EnteredResult>,
        ): GroupPredictionDto {
            groupCalls.incrementAndGet()
            groupResults += results
            return GroupPredictionDto(format = format.wire, bo = listOf(bestOf))
        }

        override suspend fun teams(sort: TeamSort, limit: Int, offset: Int): Page<TeamDto> {
            teamsCalls.incrementAndGet()
            val rows = (offset until minOf(offset + limit, teamsTotal)).map { i ->
                TeamDto(id = 500 + i, name = "Team $i", active = i % 10 != 9, scoreak = 2.0 - i * 0.01)
            }
            return Page(rows, PageMeta(limit, offset, teamsTotal))
        }

        override suspend fun team(id: Int): TeamDetailDto {
            teamCalls.incrementAndGet()
            return TeamDetailDto(
                id = id,
                name = "BASILISK",
                shortname = "BSLSK",
                meanrating = -10.0,
                smallRoster = true,
                currentPlayers = roster.map {
                    TeamMemberDto(TeamMemberPlayerDto(id = it, tag = "p$it", race = "Z", country = "FI"))
                },
                currentNonPlayers = listOf(
                    TeamMemberDto(TeamMemberPlayerDto(id = 635, tag = "RotterdaM", race = "P"), playing = false),
                ),
            )
        }

        val historyCalls = AtomicInteger()
        var historyLength = 450

        /** Pages like the server: [limit] ratings from [offset], oldest first, with a next link while more remain. */
        override suspend fun ratingHistory(id: Int, limit: Int, offset: Int): RatingHistoryPageDto {
            historyCalls.incrementAndGet()
            val ratings = (offset until minOf(offset + limit, historyLength)).map { i ->
                RatingDto(period = 10 + i, rating = i * 0.001, dev = 0.1)
            }
            val next = if (offset + limit < historyLength) "/aligulac/api/v1/players/$id/ratings?limit=$limit&offset=${offset + limit}" else null
            return RatingHistoryPageDto(ratings, PageMeta(limit, offset, historyLength, next))
        }

        override suspend fun periods(limit: Int, offset: Int): Page<PeriodDto> = error("not used")

        override suspend fun eventChildren(id: Int): EventListDto = EventListDto(listOf(EventDto(id = id + 1, fullname = "Child", parent = id)))

        override suspend fun hallOfFame(): HallOfFameDto = error("not used")

        override suspend fun peakRecords(): PeakRecordsDto = error("not used")

        override suspend fun ratingTrajectories(): RatingTrajectoriesDto = error("not used")

        override suspend fun earningsRanking(year: Int?, limit: Int, offset: Int): EarningsPageDto = error("not used")

        override suspend fun transfers(): TransfersDto = error("not used")

        override suspend fun predictMatch(playerA: Int, playerB: Int, bestOf: Int): MatchPredictionDto {
            predictionCalls.incrementAndGet()
            return MatchPredictionDto(
                players = listOf(PlayerRefDto(playerA, "A"), PlayerRefDto(playerB, "B")),
                proba = 0.6,
                probb = 0.4,
            )
        }
    }

    private val source = FakeSource()
    private val dao = FakeCacheDao()
    private var now = 1_800_000_000_000L
    private val repo = AligulacRepository(
        source = source,
        dao = dao,
        scope = CoroutineScope(SupervisorJob()),
        clock = { now },
        zone = ZoneOffset.UTC,
    )
    private val all = RankingFilter()

    @Test
    fun firstLoadFetchesAndStoresAPage() = runBlocking {
        assertEquals(RefreshResult.Updated, repo.refreshRankings(all))

        val rows = dao.rankingRows(all.key)
        assertEquals(40, rows.size)
        assertEquals(0, rows.first().listIndex)
        assertEquals(3000, rows.first().displayRating)
        assertEquals(1, source.rankingsCalls.get())
        assertEquals(1, source.latestCalls.get())
        // Ranked players are known by identity before their detail is fetched.
        assertEquals("P0", dao.players[1000]?.tag)
    }

    @Test
    fun repeatWithinTtlAndSameGenerationMakesNoRequests() = runBlocking {
        repo.refreshRankings(all)
        now += 10 * CachePolicy.MINUTE

        assertEquals(RefreshResult.Fresh, repo.refreshRankings(all))
        assertEquals(1, source.rankingsCalls.get())
        assertEquals(1, source.latestCalls.get())
    }

    @Test
    fun generationChangeRefetchesAndDropsOtherPages() = runBlocking {
        repo.refreshRankings(all, page = 0)
        repo.refreshRankings(all, page = 1)
        assertEquals(80, dao.rankingRows(all.key).size)

        now += 31 * CachePolicy.MINUTE // latest period due for its own refresh
        source.numGames = 80 // new games were rated upstream

        assertEquals(RefreshResult.Updated, repo.refreshRankings(all, page = 0))
        assertEquals(40, dao.rankingRows(all.key).size)
        assertNull("page 1 must be refetched under the new generation", dao.entries["rankings|${all.key}|1"])
        assertEquals(3, source.rankingsCalls.get())
    }

    @Test
    fun laterPagesKeepEarlierOnesWhenGenerationMatches() = runBlocking {
        repo.refreshRankings(all, page = 0)
        repo.refreshRankings(all, page = 1)
        repo.refreshRankings(all, page = 2)

        val rows = dao.rankingRows(all.key)
        assertEquals(100, rows.size) // 40 + 40 + 20
        assertEquals((0 until 100).toList(), rows.map { it.listIndex })
    }

    @Test
    fun forceRespectsTheMinimumInterval() = runBlocking {
        repo.refreshRankings(all)

        now += 30_000
        assertEquals(RefreshResult.Fresh, repo.refreshRankings(all, force = true))
        now += 31_000
        assertEquals(RefreshResult.Updated, repo.refreshRankings(all, force = true))
        assertEquals(2, source.rankingsCalls.get())
    }

    @Test
    fun failureKeepsCachedRows() = runBlocking {
        repo.refreshRankings(all)
        now += 25 * CachePolicy.HOUR
        source.failRankings = true

        val result = repo.refreshRankings(all)

        assertTrue(result is RefreshResult.Failed)
        assertTrue((result as RefreshResult.Failed).hasCachedData)
        assertTrue(result.error is RemoteDataException.RateLimited)
        assertEquals(40, dao.rankingRows(all.key).size)
    }

    @Test
    fun concurrentRefreshesShareOneRequest() = runBlocking {
        val hold = CompletableDeferred<Unit>()
        source.holdRankings = hold

        val calls = List(3) { async { repo.refreshRankings(all) } }
        repeat(20) { yield() }
        hold.complete(Unit)
        calls.forEach { it.await() }

        assertEquals(1, source.rankingsCalls.get())
    }

    @Test
    fun matchListsUpdateIdentityWithoutWipingPlayerDetail() = runBlocking {
        repo.refreshPlayer(485)
        assertEquals(2.79, dao.players[485]?.rating!!, 1e-9)

        repo.refreshPlayerMatches(485)

        val serral = dao.players.getValue(485)
        assertEquals("SerraL", serral.tag) // identity follows the newest data
        assertEquals(2.79, serral.rating!!, 1e-9) // details survive
        assertEquals("Joona Sotala", serral.name)
        assertEquals("Percival", dao.players[19468]?.tag)
        assertEquals(1, dao.matches.size)
    }

    @Test
    fun searchIsCachedPerNormalisedQueryAndServedStaleWhenOffline() = runBlocking {
        repo.search("Serral")
        repo.search("  serral ")
        assertEquals(1, source.searchCalls.get())

        now += 25 * CachePolicy.HOUR
        source.failSearch = true
        val stale = repo.search("serral")

        assertEquals(485, stale.players.single().id)
        assertEquals(2, source.searchCalls.get())
    }

    @Test
    fun predictionIsReusedUntilRatingsMove() = runBlocking {
        repo.predictMatch(49, 485, 7)
        now += 10 * CachePolicy.MINUTE
        repo.predictMatch(49, 485, 7)
        assertEquals(1, source.predictionCalls.get())

        now += 31 * CachePolicy.MINUTE
        source.numGames = 90
        repo.predictMatch(49, 485, 7)
        assertEquals(2, source.predictionCalls.get())
    }

    @Test
    fun teamRankingsPageAndCache() = runBlocking {
        assertEquals(RefreshResult.Updated, repo.refreshTeamRankings(TeamSort.ALL_KILL))
        assertEquals(50, dao.teamRankingRows("ALL_KILL").size)

        now += 10 * CachePolicy.MINUTE
        assertEquals(RefreshResult.Fresh, repo.refreshTeamRankings(TeamSort.ALL_KILL))
        assertEquals(RefreshResult.Updated, repo.refreshTeamRankings(TeamSort.ALL_KILL, page = 1))
        assertEquals(60, dao.teamRankingRows("ALL_KILL").size) // inactive teams kept so offsets line up
        assertEquals(2, source.teamsCalls.get())

        // Each sort is its own list.
        repo.refreshTeamRankings(TeamSort.RATING)
        assertEquals(3, source.teamsCalls.get())
        assertEquals(60, dao.teamRankingRows("ALL_KILL").size)
    }

    @Test
    fun teamRosterIsReplacedNotMerged() = runBlocking {
        repo.refreshTeam(505)
        assertEquals(setOf(485, 5414, 635), dao.members(505).map { it.playerId }.toSet())
        assertEquals(false, dao.members(505).single { it.playerId == 635 }.playing)
        assertEquals("RotterdaM", dao.players[635]?.tag)

        source.roster = listOf(485) // Reynor left
        now += 13 * CachePolicy.HOUR
        repo.refreshTeam(505)

        assertEquals(setOf(485, 635), dao.members(505).map { it.playerId }.toSet())
        assertEquals(2, source.teamCalls.get())
    }

    @Test
    fun headToHeadIsCachedAndForceRespectsTheMinimumInterval() = runBlocking {
        repo.headToHead(49, 485)
        now += 10 * CachePolicy.MINUTE
        repo.headToHead(49, 485)
        assertEquals(1, source.h2hCalls.get())

        repo.headToHead(49, 485, force = true) // 10 min old: forced refresh allowed
        assertEquals(2, source.h2hCalls.get())
        repo.headToHead(49, 485, force = true) // just fetched: held off
        assertEquals(2, source.h2hCalls.get())

        // Each order is its own record (A's perspective).
        repo.headToHead(485, 49)
        assertEquals(3, source.h2hCalls.get())
    }

    @Test
    fun headToHeadFallsBackToCacheWhenOffline() = runBlocking {
        repo.headToHead(49, 485)
        now += 7 * CachePolicy.HOUR
        source.failH2h = true

        val stale = repo.headToHead(49, 485)

        assertEquals("Maru", stale.playerA.tag)
        assertEquals(2, source.h2hCalls.get())
    }

    @Test
    fun recentResultsRecheckEvery30MinutesOldOnesAreKept() = runBlocking {
        val today = repo.today()
        val lastWeek = today.minusDays(7)
        repo.results(today)
        repo.results(lastWeek)
        assertEquals(2, source.resultsCalls.get())

        now += 31 * CachePolicy.MINUTE
        repo.results(today) // recent: stale after 30 minutes
        repo.results(lastWeek) // archive: still fresh
        assertEquals(3, source.resultsCalls.get())
    }

    @Test
    fun todayFollowsTheInjectedClockAndZone() {
        // 1_800_000_000_000 ms is 2027-01-15T08:00:00Z.
        assertEquals(LocalDate.of(2027, 1, 15), repo.today())
    }

    @Test
    fun eventDetailIsCached() = runBlocking {
        repo.event(159753)
        repo.event(159753)
        assertEquals(1, source.eventCalls.get())
    }

    @Test
    fun groupPredictionsAreCachedPerLineUpAndBestOf() = runBlocking {
        val lineUp = listOf(485, 49, 233, 5414)
        repo.predictGroup(PredictionFormat.DUAL, lineUp, 3)
        repo.predictGroup(PredictionFormat.DUAL, lineUp, 3)
        assertEquals(1, source.groupCalls.get())

        repo.predictGroup(PredictionFormat.DUAL, lineUp, 5) // different best-of
        repo.predictGroup(PredictionFormat.DUAL, lineUp.reversed(), 3) // different seeding
        repo.predictGroup(PredictionFormat.ROUND_ROBIN, lineUp, 3) // different format
        assertEquals(4, source.groupCalls.get())
    }

    @Test
    fun followUpPagesAreRequestedAndCachedSeparately() = runBlocking {
        repo.headToHead(49, 485)
        repo.headToHead(49, 485, after = PageCursor(mapOf("offset" to "50")))
        repo.headToHead(49, 485, after = PageCursor(mapOf("offset" to "50")))

        assertEquals(listOf(emptyMap(), mapOf("offset" to "50")), source.h2hPages)
    }

    @Test
    fun enteredResultsAreSentAndKeyTheCache() = runBlocking {
        val lineUp = listOf(485, 49, 233, 5414)
        val serralWon = listOf(EnteredResult("1", 2, 0))
        repo.predictGroup(PredictionFormat.DUAL, lineUp, 3)
        repo.predictGroup(PredictionFormat.DUAL, lineUp, 3, serralWon)
        repo.predictGroup(PredictionFormat.DUAL, lineUp, 3, serralWon)

        assertEquals(2, source.groupCalls.get())
        assertEquals(listOf(emptyList(), serralWon), source.groupResults)
    }

    @Test
    fun aFailedRefreshIsNotRetriedOnTheNextScreenOpen() = runBlocking {
        repo.refreshRankings(all)
        now += 25 * CachePolicy.HOUR
        source.failRankings = true

        assertTrue(repo.refreshRankings(all) is RefreshResult.Failed)
        now += 1_000
        val again = repo.refreshRankings(all)

        assertTrue("the earlier failure is reported again", again is RefreshResult.Failed)
        assertTrue((again as RefreshResult.Failed).hasCachedData)
        assertEquals("no second request while backing off", 2, source.rankingsCalls.get())
    }

    @Test
    fun pullToRefreshIsNotHeldBackByAnEarlierFailure() = runBlocking {
        repo.refreshRankings(all)
        now += 25 * CachePolicy.HOUR
        source.failRankings = true
        repo.refreshRankings(all)

        now += 1_000
        source.failRankings = false
        assertEquals(RefreshResult.Updated, repo.refreshRankings(all, force = true))
        assertEquals(3, source.rankingsCalls.get())
    }

    @Test
    fun aFailingLatestPeriodIsNotAskedForBeforeEveryOtherRequest() = runBlocking {
        source.failLatest = true

        repo.refreshRankings(all, page = 0)
        repo.refreshRankings(all, page = 1)
        repo.refreshPlayer(485)

        assertEquals(1, source.latestCalls.get())
        assertEquals(2, source.rankingsCalls.get())
    }

    @Test
    fun aWholeResponseLookupBacksOffToo() = runBlocking {
        repo.search("serral")
        now += 25 * CachePolicy.HOUR
        source.failSearch = true

        repo.search("serral")
        now += 1_000
        val stale = repo.search("serral")

        assertEquals(485, stale.players.single().id)
        assertEquals(2, source.searchCalls.get())
    }

    @Test
    fun ratingHistoryFollowsPagesAndIsCached() = runBlocking {
        val points = repo.ratingHistory(485)
        assertEquals(450, points.size)
        assertEquals(10, points.first().period)
        assertEquals(3, source.historyCalls.get()) // 200 + 200 + 50

        now += 10 * CachePolicy.MINUTE
        assertEquals(450, repo.ratingHistory(485).size)
        assertEquals(3, source.historyCalls.get())
    }

    @Test
    fun pastPeriodRankingsIgnoreTheRatingGeneration() = runBlocking {
        val past = RankingFilter(period = 400)
        repo.refreshRankings(past)
        now += 31 * CachePolicy.MINUTE
        source.numGames = 99 // the current period moved on; period 400's list did not

        assertEquals(RefreshResult.Fresh, repo.refreshRankings(past))
        assertEquals(1, source.rankingsCalls.get())
        assertTrue(past.key != all.key)
    }

    @Test
    fun eventChildrenMapToDomainWithTheirParent() = runBlocking {
        val children = repo.eventChildren(7)
        assertEquals(listOf(8), children.map { it.id })
        assertEquals(7, children.single().parentId)
    }

}
