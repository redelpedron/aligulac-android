package app.aligulacandroid.data.repository

import app.aligulacandroid.data.api.AligulacJson
import app.aligulacandroid.data.api.AppliedResultDto
import app.aligulacandroid.data.api.EventDto
import app.aligulacandroid.data.api.EventRefDto
import app.aligulacandroid.data.api.GroupPredictionDto
import app.aligulacandroid.data.api.H2HPlayerDto
import app.aligulacandroid.data.api.HeadToHeadDto
import app.aligulacandroid.data.api.MatchDto
import app.aligulacandroid.data.api.MatchPredictionDto
import app.aligulacandroid.data.api.Page
import app.aligulacandroid.data.api.PageMeta
import app.aligulacandroid.data.api.PlayerLiteDto
import app.aligulacandroid.data.api.PlayerRefDto
import app.aligulacandroid.data.api.PredictionOutcomeDto
import app.aligulacandroid.data.api.ResultsByDateDto
import app.aligulacandroid.data.api.ResultsEventGroupDto
import app.aligulacandroid.data.api.SearchResultDto
import app.aligulacandroid.data.db.MatchEntity
import app.aligulacandroid.data.db.PeriodEntity
import app.aligulacandroid.data.db.PlayerEntity
import app.aligulacandroid.data.db.RankingEntryEntity
import app.aligulacandroid.data.db.TeamEntity
import app.aligulacandroid.data.db.TeamMemberEntity
import app.aligulacandroid.data.db.TeamRankingEntryEntity
import app.aligulacandroid.domain.AppliedResult
import app.aligulacandroid.domain.Event
import app.aligulacandroid.domain.EventMatches
import app.aligulacandroid.domain.EventRef
import app.aligulacandroid.domain.Match
import app.aligulacandroid.domain.MatchPrediction
import app.aligulacandroid.domain.MatchSide
import app.aligulacandroid.domain.PageCursor
import app.aligulacandroid.domain.Period
import app.aligulacandroid.domain.RankingEntry
import app.aligulacandroid.domain.RemoteDataException
import app.aligulacandroid.domain.ScoreOutcome
import app.aligulacandroid.domain.Team
import app.aligulacandroid.domain.TeamMember
import app.aligulacandroid.domain.TeamOdds
import app.aligulacandroid.domain.TeamStanding
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class DomainMappersTest {
    @Test
    fun searchResultsCarryEachPlayersTeamsAndTheEvents() {
        val raw = requireNotNull(javaClass.getResource("/fixtures/search_serral.json")).readText()
        val results = AligulacJson.decodeFromString(SearchResultDto.serializer(), raw).toDomain()

        assertEquals("serral", results.query)
        assertEquals(5, results.players.size)
        assertEquals(2, results.events.size)
        val serral = results.players.first()
        assertEquals(485, serral.id)
        assertEquals("Z", serral.race)
        assertEquals("FI", serral.country)
        assertEquals("BSLSK", serral.teams.single().shortname)
        assertNull(results.players.first { it.tag == "LiquidSerral" }.country)
    }

    @Test
    fun matchPredictionKeepsTheOddsAndEveryScore() {
        val dto = MatchPredictionDto(
            players = listOf(PlayerRefDto(49, "Maru"), PlayerRefDto(485, "Serral")),
            proba = 0.3124,
            probb = 0.6876,
            outcomes = listOf(PredictionOutcomeDto(prob = 0.2, sca = 2, scb = 0), PredictionOutcomeDto(prob = 0.35, sca = 0, scb = 2)),
        )

        assertEquals(
            MatchPrediction(0.3124, 0.6876, listOf(ScoreOutcome(2, 0, 0.2), ScoreOutcome(0, 2, 0.35))),
            dto.toDomain(),
        )
    }

    @Test
    fun groupPredictionFromTheCapturedDualGroup() {
        val raw = requireNotNull(javaClass.getResource("/fixtures/predict_dual.json")).readText()
        val prediction = AligulacJson.decodeFromString(GroupPredictionDto.serializer(), raw).toDomain()

        assertEquals("Serral", prediction.standings.first().player.tag)
        assertEquals(4, prediction.standings.first().probabilities.size)
        assertEquals(5, prediction.likelyMatches.size)
        assertNull(prediction.teamOdds)
    }

    @Test
    fun teamOddsExistOnlyWhenTheServerSentBothSides() {
        assertEquals(
            TeamOdds(teamA = 0.55, draw = 0.1, teamB = 0.35),
            GroupPredictionDto(proba = 0.55, probb = 0.35, probDraw = 0.1).toDomain().teamOdds,
        )
        assertNull(GroupPredictionDto(proba = 0.55).toDomain().teamOdds)
        assertNull(GroupPredictionDto().toDomain().teamOdds)
    }

    @Test
    fun enteredResultsKeepTheirReasonWhenTheServerSkippedThem() {
        val dto = GroupPredictionDto(
            applied = listOf(AppliedResultDto(id = "a", ok = true), AppliedResultDto(id = "b", ok = false, skipped = "already played")),
        )

        assertEquals(
            listOf(AppliedResult("a", true, null), AppliedResult("b", false, "already played")),
            dto.toDomain().applied,
        )
    }

    @Test
    fun cachedMatchRowBecomesAMatchWithTheRacesPlayedInIt() {
        val row = MatchEntity(
            id = 499557, matchDate = "2026-10-16", period = 435,
            plaId = 485, plaTag = "Serral", plaRace = "Z", plaCountry = "FI",
            plbId = 19468, plbTag = "Percival", plbRace = "T", plbCountry = "KR",
            sca = 3, scb = 0, rca = "Z", rcb = "T", bestOf = 5, offline = false, game = "LotV",
            eventId = 159753, eventName = "Basilisk Big Brain Bouts #130 Match 3",
            rtaRating = null, rtaVsP = null, rtaVsT = null, rtaVsZ = null,
            rtbRating = null, rtbVsP = null, rtbVsT = null, rtbVsZ = null,
            fetchedAt = 0,
        )

        assertEquals(
            Match(
                id = 499557, date = "2026-10-16",
                sideA = MatchSide(playerId = 485, tag = "Serral", country = "FI", race = "Z", score = 3),
                sideB = MatchSide(playerId = 19468, tag = "Percival", country = "KR", race = "T", score = 0),
                offline = false,
                event = EventRef(159753, "Basilisk Big Brain Bouts #130 Match 3"),
            ),
            row.toDomain(),
        )
        assertNull(row.copy(eventId = null, eventName = null).toDomain().event)
    }

    private val wireMatch = MatchDto(
        id = 499557, date = "2026-10-16", period = 435,
        pla = PlayerLiteDto(485, "Serral", "Z", "FI"), plb = PlayerLiteDto(19468, "Percival", "T", "KR"),
        sca = 3, scb = 0, rca = "Z", rcb = "T",
        eventobj = EventRefDto(159753, "Basilisk Big Brain Bouts #130 Match 3"),
    )

    @Test
    fun aMatchFromTheWireEqualsTheSameMatchFromTheCache() {
        assertEquals(wireMatch.toEntity(fetchedAt = 0).toDomain(), wireMatch.toDomain())
        val noEvent = wireMatch.copy(eventobj = null)
        assertEquals(noEvent.toEntity(fetchedAt = 0).toDomain(), noEvent.toDomain())
    }

    @Test
    fun aMatchPageKeepsTheTotalAndTurnsTheNextLinkIntoACursor() {
        val page = Page(
            data = listOf(wireMatch),
            page = PageMeta(limit = 50, offset = 0, total = 120, next = "/aligulac/api/v1/events/9/matches?limit=50&offset=50"),
        ).toDomain()

        assertEquals(listOf(wireMatch.toDomain()), page.matches)
        assertEquals(120, page.total)
        assertEquals(PageCursor(mapOf("offset" to "50")), page.next)
        assertNull(Page(data = listOf(wireMatch), page = PageMeta(total = 1)).toDomain().next)
    }

    @Test
    fun eventKeepsWhatTheEventScreenShows() {
        val dto = EventDto(id = 9, name = "Finals", fullname = "Big Cup Finals", type = "event", earliest = "2026-10-01", latest = "2026-10-03")

        assertEquals(Event(9, "Finals", "Big Cup Finals", "event", "2026-10-01", "2026-10-03"), dto.toDomain())
    }

    @Test
    fun aDaysResultsKeepTheirEventGroupsAndNeighbouringDays() {
        val dto = ResultsByDateDto(
            date = "2026-11-13",
            events = listOf(ResultsEventGroupDto(event = EventRefDto(7, "Cup #1"), matches = listOf(wireMatch))),
            matchCount = 1,
            prevDate = "2026-11-12",
            nextDate = "not a date",
        )

        val day = dto.toDomain()

        assertEquals(LocalDate.of(2026, 11, 13), day.date)
        assertEquals(LocalDate.of(2026, 11, 12), day.previousDate)
        assertNull(day.nextDate) // a neighbour we cannot read is simply not offered
        assertEquals(listOf(EventMatches(EventRef(7, "Cup #1"), listOf(wireMatch.toDomain()))), day.groups)
    }

    @Test
    fun aDayWeCannotReadIsAMalformedResponseNotACrash() {
        try {
            ResultsByDateDto(date = "tomorrow").toDomain()
            fail("expected RemoteDataException.Malformed")
        } catch (expected: RemoteDataException.Malformed) {
            // the ViewModel shows this as an error line
        }
    }

    @Test
    fun headToHeadFromTheCapturedResponse() {
        val raw = requireNotNull(javaClass.getResource("/fixtures/h2h_49_485.json")).readText()
        val record = AligulacJson.decodeFromString(HeadToHeadDto.serializer(), raw).toDomain()

        assertEquals("Maru", record.playerA.tag)
        assertEquals("Cho Seong Ju", record.playerA.name) // the display name wins over the Korean name
        assertEquals(9 to 26, record.matchesA to record.matchesB)
        assertEquals(34 to 72, record.gamesA to record.gamesB)
        assertEquals(2, record.meetings.matches.size)
        assertEquals(37, record.meetings.total)
        assertEquals(PageCursor(mapOf("offset" to "2")), record.meetings.next)
    }

    @Test
    fun aBlankPlayerNameIsNoName() {
        assertNull(H2HPlayerDto(id = 1, tag = "X", race = "T", displayName = "  ", name = "").toDomain().name)
        assertEquals("Real", H2HPlayerDto(id = 1, tag = "X", race = "T", displayName = null, name = "Real").toDomain().name)
    }

    @Test
    fun rankingRowKeepsItsListPositionAndTeamTag() {
        val row = RankingEntryEntity(
            filterKey = "k", listIndex = 1, listRank = 2, overallPosition = 2, positionDelta = 0,
            playerId = 233, tag = "herO", race = "P", country = "KR", teamShortName = "T1",
            rating = 2.5762670733981627, ratingVsP = -0.1610866798041663,
            ratingVsT = 0.10073067994881031, ratingVsZ = 0.06035599985535599,
            dev = 0.09, decay = 0, displayRating = 3576, ratingDiff = 0.005878313455820017,
        )

        assertEquals(
            RankingEntry(
                rank = 2, playerId = 233, tag = "herO", race = "P", country = "KR", team = "T1",
                displayRating = 3576, rating = 2.5762670733981627, ratingVsP = -0.1610866798041663,
                ratingVsT = 0.10073067994881031, ratingVsZ = 0.06035599985535599, ratingDiff = 0.005878313455820017,
            ),
            row.toDomain(),
        )
    }

    @Test
    fun aPlayerRowSplitsItsAliasesAndSaysWhetherDetailHasLanded() {
        val fetched = PlayerEntity(
            id = 485, tag = "Serral", race = "Z", country = "FI", name = "Joona Sotala",
            aliases = "Serral\n\nJoona\n", rating = 2.79, totalEarnings = 1_234_567, teamId = 505, teamName = "BASILISK",
            detailFetchedAt = 1L,
        ).toDomain()

        assertEquals(listOf("Serral", "Joona"), fetched.aliases)
        assertEquals(2.79, fetched.rating)
        assertEquals(505, fetched.teamId)
        assertTrue(fetched.hasDetail)

        val listedOnly = PlayerEntity(id = 1, tag = "X", race = "S", country = null).toDomain()
        assertEquals(emptyList<String>(), listedOnly.aliases)
        assertFalse(listedOnly.hasDetail)
    }

    @Test
    fun aRosterRowKeepsWhoItIsAndWhetherTheyPlay() {
        val row = TeamMemberEntity(505, 485, "Serral", "Z", "FI", null, playing = false, since = "2020-01-01")

        assertEquals(TeamMember(playerId = 485, tag = "Serral", race = "Z", country = "FI", name = null, playing = false), row.toDomain())
    }

    @Test
    fun aTeamPageRowAndARankingRowKeepTheirOwnFields() {
        val page = TeamEntity(
            id = 505, name = "BASILISK", shortName = "BSLSK", active = true, meanRating = 1.5, smallRoster = false,
            scoreAk = 2.0, scorePl = 3.0, founded = "2019-03-01", disbanded = null, fetchedAt = 1L,
        )
        val listRow = TeamRankingEntryEntity(
            sortKey = "ALL_KILL", listIndex = 4, teamId = 505, name = "BASILISK", shortName = "BSLSK", active = false,
            meanRating = 1.5, smallRoster = false, scoreAk = 2.0, scorePl = 3.0, numPlayers = 12,
        )

        assertEquals(Team(505, "BASILISK", "BSLSK", 1.5, false, 2.0, 3.0, "2019-03-01", null), page.toDomain())
        assertEquals(TeamStanding(505, "BASILISK", "BSLSK", false, 1.5, false, 2.0, 3.0, 12), listRow.toDomain())
    }

    @Test
    fun periodKeepsWhatTheRankingsScreenShows() {
        val row = PeriodEntity(
            id = 437, startDate = "2026-11-01", endDate = "2026-11-15",
            computed = true, needsRecompute = false, numGames = 76, fetchedAt = 123,
        )
        assertEquals(Period(id = 437, startDate = "2026-11-01", endDate = "2026-11-15"), row.toDomain())
    }
}
