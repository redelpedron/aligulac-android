package app.aligulite.ui.model

import app.aligulite.data.api.AligulacApiException
import app.aligulite.data.db.MatchEntity
import app.aligulite.data.db.PlayerEntity
import app.aligulite.data.db.RankingEntryEntity
import app.aligulite.data.db.TeamRankingEntryEntity
import app.aligulite.data.repository.RefreshResult
import app.aligulite.domain.Display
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
        assertNull(rows[0].proleague)
    }
}
