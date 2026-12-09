package app.aligulacandroid.ui.model

import app.aligulacandroid.data.api.AligulacApiException
import app.aligulacandroid.data.api.AligulacJson
import app.aligulacandroid.data.api.EventDto
import app.aligulacandroid.data.api.HeadToHeadDto
import app.aligulacandroid.data.api.MatchPredictionDto
import app.aligulacandroid.data.api.PlayerRefDto
import app.aligulacandroid.data.api.PredictionOutcomeDto
import app.aligulacandroid.data.api.ResultsByDateDto
import java.io.IOException
import java.time.LocalDate
import app.aligulacandroid.data.db.MatchEntity
import app.aligulacandroid.data.db.PlayerEntity
import app.aligulacandroid.data.db.RankingEntryEntity
import app.aligulacandroid.data.db.TeamMemberEntity
import app.aligulacandroid.data.db.TeamRankingEntryEntity
import app.aligulacandroid.data.repository.RefreshResult
import app.aligulacandroid.data.repository.toEntity
import app.aligulacandroid.domain.Display
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UiModelsTest {

    // Serral vs Percival, match 499557 from the captured API sample.
    private val match = MatchEntity(
        id = 499557, matchDate = "2026-10-16", period = 435,
        plaId = 485, plaTag = "Serral", plaRace = "Z", plaCountry = "FI",
        plbId = 19468, plbTag = "Percival", plbRace = "T", plbCountry = "KR",
        sca = 3, scb = 0, rca = "Z", rcb = "T", bestOf = 5, offline = false, game = "LotV",
        eventId = 159753, eventName = "Basilisk Big Brain Bouts #130 Match 3",
        rtaRating = null, rtaVsP = null, rtaVsT = null, rtaVsZ = null,
        rtbRating = null, rtbVsP = null, rtbVsT = null, rtbVsZ = null,
        fetchedAt = 0,
    )

    @Test
    fun matchFromWinnersSide() {
        val ui = match.toUi(playerId = 485)
        assertEquals(3, ui.ownScore)
        assertEquals(0, ui.opponentScore)
        assertTrue(ui.won)
        assertEquals("Percival", ui.opponentTag)
        assertEquals("T", ui.opponentRace)
        assertEquals("🇰🇷", ui.opponentFlag) // 🇰🇷
    }

    @Test
    fun matchFromLosersSide() {
        val ui = match.toUi(playerId = 19468)
        assertEquals(0, ui.ownScore)
        assertEquals(3, ui.opponentScore)
        assertFalse(ui.won)
        assertEquals(485, ui.opponentId)
        assertEquals("Z", ui.opponentRace)
    }

    @Test
    fun rankingRowUsesServerDisplayRatingAndScalesTheRest() {
        // herO's row from the captured rankings sample.
        val row = RankingEntryEntity(
            filterKey = "k", listIndex = 1, listRank = 2, overallPosition = 2, positionDelta = 0,
            playerId = 233, tag = "herO", race = "P", country = "KR", teamShortName = "T1",
            rating = 2.5762670733981627, ratingVsP = -0.1610866798041663,
            ratingVsT = 0.10073067994881031, ratingVsZ = 0.06035599985535599,
            dev = 0.09, decay = 0, displayRating = 3576, ratingDiff = 0.005878313455820017,
        ).toUi()

        assertEquals(3576, row.rating)
        assertEquals(3415, row.vsP)
        assertEquals(3677, row.vsT)
        assertEquals(3637, row.vsZ)
        assertEquals(6, row.diff)
        assertEquals("T1", row.team)
    }

    @Test
    fun playerWithoutDetailHasNoRatingYet() {
        val ui = PlayerEntity(id = 1, tag = "X", race = "S", country = null).toUi()
        assertNull(ui.rating)
        assertFalse(ui.hasDetail)
        assertTrue(ui.aliases.isEmpty())
        assertNull(ui.earnings)
    }

    @Test
    fun playerDetail() {
        val ui = PlayerEntity(
            id = 485, tag = "Serral", race = "Z", country = "FI", name = "Joona Sotala",
            aliases = "Serral\nJoona", rating = 2.7973903819858736, ratingVsP = 0.0939,
            ratingVsT = 0.1246, ratingVsZ = -0.2185, totalEarnings = 1_234_567, detailFetchedAt = 1,
        ).toUi()
        assertEquals(3797, ui.rating)
        assertEquals(listOf("Serral", "Joona"), ui.aliases)
        assertEquals("$1,234,567", ui.earnings)
    }

    @Test
    fun refreshMessages() {
        assertNull(RefreshResult.Fresh.userMessage())
        assertNull(RefreshResult.Updated.userMessage())
        assertEquals(
            "Aligulac asked us to slow down (retry in 30s) · showing saved data",
            RefreshResult.Failed(AligulacApiException.RateLimited(30), hasCachedData = true).userMessage(),
        )
        assertEquals(
            "Aligulac returned an error (500)",
            RefreshResult.Failed(AligulacApiException.Http(500, null), hasCachedData = false).userMessage(),
        )
    }

    @Test
    fun requestFailuresNameTheCause() {
        assertEquals("No connection to Aligulac", AligulacApiException.Network(IOException("offline")).userMessage())
        assertEquals("Aligulac returned an error (503)", AligulacApiException.Http(503, null).userMessage())
        assertEquals(
            "Unexpected response from Aligulac",
            AligulacApiException.Malformed(IllegalArgumentException("bad body")).userMessage(),
        )
    }

    @Test
    fun displayHelpers() {
        assertEquals("🇫🇮", Display.flag("fi")) // 🇫🇮
        assertNull(Display.flag(null))
        assertNull(Display.flag("F1"))
        assertEquals("+6", Display.signed(6))
        assertEquals("−4", Display.signed(-4))
        assertEquals("±0", Display.signed(0))
        assertEquals("Race switcher", Display.raceName("S"))
    }

    @Test
    fun teamRowsHideInactiveAndRespectSmallRosterSentinel() {
        fun entry(i: Int, active: Boolean, rating: Double?, small: Boolean) = TeamRankingEntryEntity(
            sortKey = "ALL_KILL", listIndex = i, teamId = 100 + i, name = "Team $i", shortName = "T$i",
            active = active, meanRating = rating, smallRoster = small, scoreAk = 1.234, scorePl = null,
            numPlayers = 3,
        )
        val rows = listOf(
            entry(0, active = true, rating = 1.5, small = false),
            entry(1, active = false, rating = 1.4, small = false),
            entry(2, active = true, rating = -10.0, small = true),
        ).toTeamRows()

        assertEquals(listOf(1, 2), rows.map { it.rank })
        assertEquals(listOf(100, 102), rows.map { it.teamId })
        assertEquals(2500, rows[0].rating)
        assertNull(rows[1].rating)
        assertEquals("1.23", rows[0].allKill)
        assertEquals(3, rows[0].playerCount)
        assertNull(rows[0].proleague)
    }

    @Test
    fun headToHeadSeenFromPlayerA() {
        val raw = requireNotNull(javaClass.getResource("/fixtures/h2h_49_485.json")).readText()
        val ui = AligulacJson.decodeFromString(HeadToHeadDto.serializer(), raw).toUi()

        assertEquals("Maru", ui.a.tag)
        assertEquals("Cho Seong Ju", ui.a.name)
        assertEquals(9 to 26, ui.matchesA to ui.matchesB)
        assertEquals(37, ui.totalMatches)
        val first = ui.matches.first()
        assertEquals(0, first.ownScore) // Maru lost 0-1
        assertFalse(first.won)
        assertEquals("Serral", first.opponentTag)
    }

    @Test
    fun matchesMapTheSameFromTheWireAsFromTheCache() {
        val raw = requireNotNull(javaClass.getResource("/fixtures/h2h_49_485.json")).readText()
        val page = AligulacJson.decodeFromString(HeadToHeadDto.serializer(), raw)
        assertTrue(page.data.isNotEmpty())
        for (playerId in listOf(page.playerA.id, page.playerB.id)) {
            for (match in page.data) {
                assertEquals(match.toEntity(fetchedAt = 0).toUi(playerId), match.toUi(playerId))
            }
        }
    }

    @Test
    fun matchPredictionPercentages() {
        val ui = MatchPredictionDto(
            players = listOf(PlayerRefDto(49, "Maru"), PlayerRefDto(485, "Serral")),
            proba = 0.3124,
            probb = 0.6876,
            outcomes = listOf(PredictionOutcomeDto(0.2, 2, 0), PredictionOutcomeDto(0.35, 0, 2)),
        ).toUi(bestOf = 3)

        assertEquals("31.2%", ui.percentA)
        assertEquals("68.8%", ui.percentB)
        assertEquals(0.3124f, ui.probA, 1e-6f)
        assertTrue(ui.outcomes[0].aWins)
        assertFalse(ui.outcomes[1].aWins)
        assertEquals("35.0%", ui.outcomes[1].probability)
    }

    @Test
    fun resultsDayGroupsMatchesByEvent() {
        val raw = requireNotNull(javaClass.getResource("/fixtures/results_2026-11-13.json")).readText()
        val ui = AligulacJson.decodeFromString(ResultsByDateDto.serializer(), raw).toUi()

        assertEquals("Fri 13 Nov 2026", ui.dateLabel)
        assertEquals(LocalDate.of(2026, 11, 12), ui.previousDate)
        assertEquals(LocalDate.of(2026, 11, 14), ui.nextDate)
        assertEquals(8, ui.groups.size)
        val first = ui.groups.first()
        assertEquals("SC2Online Elite Rising Star #21 LB Round 6", first.eventName)
        val match = first.matches.single()
        assertEquals("ART", match.aTag)
        assertEquals(2 to 1, match.scoreA to match.scoreB)
        assertEquals("\uD83C\uDDF7\uD83C\uDDFA", match.aFlag) // RU
        // The R (random) player keeps the race they were listed with in that match.
        assertEquals("R", ui.groups.flatMap { it.matches }.single { it.bTag == "HackErIsTop" }.bRace)
    }

    @Test
    fun eventDates() {
        assertEquals("2014-08-30 – 2015-02-21", EventDto(1, fullname = "x", earliest = "2014-08-30", latest = "2015-02-21").toUi().dates)
        assertEquals("2014-08-30", EventDto(1, fullname = "x", earliest = "2014-08-30", latest = "2014-08-30").toUi().dates)
        assertNull(EventDto(1, fullname = "x").toUi().dates)
        assertEquals("Category", EventDto(1, fullname = "x", type = "category").toUi().kind)
        assertEquals("x", EventDto(1, fullname = "x").toUi().name)
    }

    @Test
    fun rosterRatingComesFromTheCachedDetail() {
        val member = TeamMemberEntity(505, 485, "Serral", "Z", "FI", null, playing = true, since = null)
        val notFetched = member.toUi()
        assertNull(notFetched.rating)
        assertFalse(notFetched.ratingKnown)

        val unrated = member.toUi(PlayerEntity(485, "Serral", "Z", "FI", detailFetchedAt = 1L))
        assertNull(unrated.rating)
        assertTrue(unrated.ratingKnown)

        val rated = member.toUi(PlayerEntity(485, "Serral", "Z", "FI", rating = 2.7973903819858736, detailFetchedAt = 1L))
        assertEquals(3797, rated.rating)
    }

    @Test
    fun playerHeaderLinksTheCurrentTeam() {
        val header = PlayerEntity(485, "Serral", "Z", "FI", teamId = 505, teamName = "BASILISK", detailFetchedAt = 1L).toUi()
        assertEquals(505, header.teamId)
        assertEquals("BASILISK", header.teamName)
    }
}
