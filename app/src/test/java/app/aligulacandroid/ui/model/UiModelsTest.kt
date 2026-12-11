package app.aligulacandroid.ui.model

import app.aligulacandroid.R
import app.aligulacandroid.data.api.AligulacJson
import app.aligulacandroid.data.api.HeadToHeadDto
import app.aligulacandroid.data.api.ResultsByDateDto
import app.aligulacandroid.data.repository.toDomain
import app.aligulacandroid.domain.Event
import app.aligulacandroid.domain.EventRef
import app.aligulacandroid.domain.Match
import app.aligulacandroid.domain.MatchPrediction
import app.aligulacandroid.domain.MatchSide
import app.aligulacandroid.domain.Player
import app.aligulacandroid.domain.RankingEntry
import app.aligulacandroid.domain.RemoteDataException
import app.aligulacandroid.domain.ScoreOutcome
import app.aligulacandroid.domain.Team
import app.aligulacandroid.domain.TeamMember
import app.aligulacandroid.domain.TeamStanding
import app.aligulacandroid.ui.text.UiText
import java.io.IOException
import java.time.LocalDate
import java.util.Locale
import app.aligulacandroid.data.repository.RefreshResult
import app.aligulacandroid.domain.Display
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UiModelsTest {

    // Serral vs Percival, match 499557 from the captured API sample.
    private val match = Match(
        id = 499557, date = "2026-10-16",
        sideA = MatchSide(playerId = 485, tag = "Serral", country = "FI", race = "Z", score = 3),
        sideB = MatchSide(playerId = 19468, tag = "Percival", country = "KR", race = "T", score = 0),
        offline = false,
        event = EventRef(159753, "Basilisk Big Brain Bouts #130 Match 3"),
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
        val row = RankingEntry(
            rank = 2, playerId = 233, tag = "herO", race = "P", country = "KR", team = "T1",
            displayRating = 3576, rating = 2.5762670733981627, ratingVsP = -0.1610866798041663,
            ratingVsT = 0.10073067994881031, ratingVsZ = 0.06035599985535599, ratingDiff = 0.005878313455820017,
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
        val ui = Player(id = 1, tag = "X", race = "S", country = null).toUi()
        assertNull(ui.rating)
        assertFalse(ui.hasDetail)
        assertTrue(ui.aliases.isEmpty())
        assertNull(ui.earnings)
    }

    @Test
    fun playerDetail() {
        val ui = Player(
            id = 485, tag = "Serral", race = "Z", country = "FI", name = "Joona Sotala",
            aliases = listOf("Serral", "Joona"), rating = 2.7973903819858736, ratingVsP = 0.0939,
            ratingVsT = 0.1246, ratingVsZ = -0.2185, totalEarnings = 1_234_567, hasDetail = true,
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
            UiText.of(R.string.error_showing_saved_data, UiText.of(R.string.error_aligulac_rate_limited, 30L)),
            RefreshResult.Failed(RemoteDataException.RateLimited(30), hasCachedData = true).userMessage(),
        )
        assertEquals(
            UiText.of(R.string.error_aligulac_http, 500),
            RefreshResult.Failed(RemoteDataException.Http(500, null), hasCachedData = false).userMessage(),
        )
    }

    @Test
    fun requestFailuresNameTheCause() {
        assertEquals(UiText.of(R.string.error_aligulac_network), RemoteDataException.Network(IOException("offline")).userMessage())
        assertEquals(UiText.of(R.string.error_aligulac_http, 503), RemoteDataException.Http(503, null).userMessage())
        assertEquals(
            UiText.of(R.string.error_aligulac_malformed),
            RemoteDataException.Malformed(IllegalArgumentException("bad body")).userMessage(),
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
    }

    @Test
    fun teamRowsHideInactiveAndRespectSmallRosterSentinel() {
        fun entry(i: Int, active: Boolean, rating: Double?, small: Boolean) = TeamStanding(
            teamId = 100 + i, name = "Team $i", shortName = "T$i", active = active, meanRating = rating,
            smallRoster = small, allKillScore = 1.234, proleagueScore = null, playerCount = 3,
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
        val ui = AligulacJson.decodeFromString(HeadToHeadDto.serializer(), raw).toDomain().toUi()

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
    fun matchPredictionPercentages() {
        val ui = MatchPrediction(
            probabilityA = 0.3124,
            probabilityB = 0.6876,
            outcomes = listOf(ScoreOutcome(2, 0, 0.2), ScoreOutcome(0, 2, 0.35)),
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
        val ui = AligulacJson.decodeFromString(ResultsByDateDto.serializer(), raw).toDomain().toUi()

        assertEquals("Fri 13 Nov 2026", dayLabel(ui.date, Locale.ENGLISH))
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
        fun event(type: String? = null, earliest: String? = null, latest: String? = null) =
            Event(id = 1, name = "", fullname = "x", type = type, earliest = earliest, latest = latest)

        assertEquals("2014-08-30 – 2015-02-21", event(earliest = "2014-08-30", latest = "2015-02-21").toUi().dates)
        assertEquals("2014-08-30", event(earliest = "2014-08-30", latest = "2014-08-30").toUi().dates)
        assertNull(event().toUi().dates)
        assertEquals("Category", event(type = "category").toUi().kind)
        assertEquals("x", event().toUi().name)
    }

    @Test
    fun teamHeaderHidesAShortNameThatRepeatsTheNameAndTheSmallRosterSentinel() {
        val team = Team(
            id = 505, name = "BASILISK", shortName = "BASILISK", meanRating = -10.0, smallRoster = true,
            allKillScore = 2.0, proleagueScore = null, founded = "2019-03-01", disbanded = null,
        ).toUi()

        assertNull(team.shortName)
        assertNull(team.rating)
        assertEquals("2.00", team.allKill)
        assertEquals("2019-03-01", team.founded)
    }

    @Test
    fun rosterRatingComesFromTheCachedDetail() {
        val member = TeamMember(playerId = 485, tag = "Serral", race = "Z", country = "FI", name = null, playing = true)
        val notFetched = member.toUi()
        assertNull(notFetched.rating)
        assertFalse(notFetched.ratingKnown)

        val unrated = member.toUi(Player(485, "Serral", "Z", "FI", hasDetail = true))
        assertNull(unrated.rating)
        assertTrue(unrated.ratingKnown)

        val rated = member.toUi(Player(485, "Serral", "Z", "FI", rating = 2.7973903819858736, hasDetail = true))
        assertEquals(3797, rated.rating)
    }

    @Test
    fun playerHeaderLinksTheCurrentTeam() {
        val header = Player(485, "Serral", "Z", "FI", teamId = 505, teamName = "BASILISK", hasDetail = true).toUi()
        assertEquals(505, header.teamId)
        assertEquals("BASILISK", header.teamName)
    }
}
