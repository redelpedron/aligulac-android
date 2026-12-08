package app.aligulacandroid.data.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DtoParsingTest {
    private val json = AligulacJson

    @Test
    fun searchResponseIsNotEnveloped() {
        val result = json.decodeFromString(SearchResultDto.serializer(), Fixtures.read("search_serral.json"))

        assertEquals("serral", result.query)
        assertEquals(5, result.players.size)
        assertEquals(2, result.events.size)
        val serral = result.players.first()
        assertEquals(485, serral.id)
        assertEquals("Z", serral.race)
        assertEquals("FI", serral.country)
        assertEquals("BSLSK", serral.teams.single().shortname)
        assertNull(result.players.first { it.tag == "LiquidSerral" }.country)
    }

    @Test
    fun playerMatchesPage() {
        val page = json.decodeFromString(
            Page.serializer(MatchDto.serializer()),
            Fixtures.read("player_485_matches.json"),
        )

        assertEquals(1756, page.page.total)
        assertEquals(2, page.data.size)
        val first = page.data[0]
        assertEquals(499557L, first.id)
        assertEquals("Percival", first.plb.tag)
        assertEquals(3, first.sca)
        assertEquals(159753, first.eventobj?.id)
        assertEquals(2.7888221160652824, first.rta!!.rating, 1e-12)
        assertEquals(-0.21846064363395826, first.rta!!.ratingVsZ, 1e-12)
        assertFalse(first.offline)
        assertTrue(page.data[1].offline)
        assertEquals(1, page.data[1].bestof)
    }

    @Test
    fun latestPeriod() {
        val period = json.decodeFromString(PeriodDto.serializer(), Fixtures.read("periods_latest.json"))

        assertEquals(437, period.id)
        assertEquals("2026-11-12", period.start)
        assertEquals("2026-11-25", period.end)
        assertTrue(period.computed)
        assertFalse(period.needsRecompute)
        assertEquals(76, period.numGames)
    }

    @Test
    fun rankingsPage() {
        val page = json.decodeFromString(RankingsPageDto.serializer(), Fixtures.read("rankings_live.json"))

        assertEquals(289, page.page.total)
        assertEquals(2, page.data.size)
        val serral = page.data[0]
        assertEquals(1, serral.rank)
        assertEquals("Serral", serral.player.tag)
        assertEquals(3797, serral.rating.displayRating)
        assertEquals(2, serral.rating.decay)
        assertEquals(2, serral.rating.positionVsZ)
        assertEquals("BSLSK", serral.team?.shortname)
        assertEquals(1, serral.prev?.position)
        val hero = page.data[1]
        assertEquals(0.005878313455820017, hero.ratingDiff!!, 1e-15)
        assertEquals(2.5703887599423427, hero.prev?.rating!!, 1e-15)
        assertEquals(437, page.period?.id)
        assertEquals(76, page.period?.numGames)
    }

    @Test
    fun problemBody() {
        val problem = json.decodeFromString(ProblemDto.serializer(), Fixtures.read("problem_429.json"))

        assertEquals(429, problem.status)
        assertEquals(30, problem.retryAfter)
        assertEquals("Too Many Requests", problem.title)
    }

    @Test
    fun teamDetailWithRoster() {
        val team = json.decodeFromString(TeamDetailDto.serializer(), Fixtures.read("team_505.json"))

        assertEquals("BASILISK", team.name)
        assertEquals("BSLSK", team.shortname)
        assertTrue(team.smallRoster)
        assertEquals(-10.0, team.meanrating!!, 0.0)
        assertEquals(0.9892592592592604, team.scoreak!!, 1e-15)
        assertEquals(listOf("Reynor", "Serral", "trigger"), team.currentPlayers.map { it.player.tag })
        assertNull(team.currentPlayers.single { it.player.tag == "trigger" }.player.name)
        assertFalse(team.currentNonPlayers.single().playing)
    }

    @Test
    fun teamListFromSchema() {
        val page = json.decodeFromString(Page.serializer(TeamDto.serializer()), Fixtures.read("teams_synthetic.json"))

        assertEquals(3, page.data.size)
        assertFalse(page.data[2].active)
        assertNull(page.data[2].scoreak)
        assertNull(page.data[2].shortname)
    }

    @Test
    fun headToHead() {
        val h2h = json.decodeFromString(HeadToHeadDto.serializer(), Fixtures.read("h2h_49_485.json"))

        assertEquals(37, h2h.page.total)
        assertEquals(2, h2h.data.size)
        assertEquals("Maru", h2h.playerA.tag)
        assertEquals("Cho Seong Ju", h2h.playerA.displayName)
        assertEquals(485, h2h.playerB.id)
        assertEquals(9, h2h.summary.matchesA)
        assertEquals(26, h2h.summary.matchesB)
        assertEquals(34, h2h.summary.gamesA)
        assertEquals(72, h2h.summary.gamesB)
    }

    @Test
    fun resultsByDate() {
        val day = json.decodeFromString(ResultsByDateDto.serializer(), Fixtures.read("results_2026-11-13.json"))

        assertEquals("2026-11-13", day.date)
        assertEquals(18, day.matchCount)
        assertEquals(8, day.events.size)
        assertEquals(18, day.events.sumOf { it.matches.size })
        assertEquals("2026-11-12", day.prevDate)
        assertEquals("2026-11-14", day.nextDate)
        assertEquals(160070, day.events.first().event.id)
    }

    @Test
    fun eventsList() {
        val page = json.decodeFromString(Page.serializer(EventDto.serializer()), Fixtures.read("events_list.json"))

        assertEquals(155079, page.page.total)
        val root = page.data[0]
        assertEquals("category", root.type)
        assertNull(root.parent)
        assertEquals(41205, page.data[1].parent)
        assertEquals("2014-08-30", page.data[1].earliest)
    }

    @Test
    fun eventMatches() {
        val page = json.decodeFromString(Page.serializer(MatchDto.serializer()), Fixtures.read("event_159753_matches.json"))

        assertEquals(1, page.page.total)
        assertEquals(499557L, page.data.single().id)
    }

    @Test
    fun dualPrediction() {
        val p = json.decodeFromString(GroupPredictionDto.serializer(), Fixtures.read("predict_dual.json"))

        assertEquals("dual", p.format)
        assertEquals(listOf(3), p.bo)
        assertEquals(listOf("Serral", "herO", "Maru", "Reynor"), p.table.map { it.player.tag })
        assertEquals(4, p.table.first().probs.size)
        assertEquals(0.5582279663877441, p.table.first().probs.first(), 1e-15)
        assertEquals(5, p.meanres.size)
        assertEquals("Final match", p.meanres.last().eventText)
        assertNull(p.proba)
    }

    @Test
    fun bracketPrediction() {
        val p = json.decodeFromString(GroupPredictionDto.serializer(), Fixtures.read("predict_sebracket.json"))

        assertEquals("sebracket", p.format)
        assertEquals(2, p.nrounds)
        assertEquals(3, p.table.first().probs.size)
        assertEquals("2-1", p.meanres.last().identifier)
        assertEquals(2, p.meanres.last().scoreA)
    }

    @Test
    fun liveTeamListCarriesRosterSize() {
        val page = json.decodeFromString(Page.serializer(TeamDto.serializer()), Fixtures.read("teams_live.json"))

        assertEquals(528, page.page.total)
        assertEquals(listOf(3, 8), page.data.map { it.numPlayers })
        assertEquals(1.9992528928184554, page.data[1].meanrating!!, 1e-15)
        assertEquals(mapOf("offset" to "2", "sort" to "-ak"), page.page.nextPageQuery())
    }

    @Test
    fun proleaguePrediction() {
        val p = json.decodeFromString(GroupPredictionDto.serializer(), Fixtures.read("predict_proleague.json"))

        assertEquals(0.3000000000000002, p.proba!!, 1e-12)
        assertEquals(0.4860000000000004, p.probDraw!!, 1e-12)
        assertTrue(p.table.isEmpty())
        assertEquals(listOf("Serral", "Maru"), p.meanres.map { it.pla.tag })
    }

    @Test
    fun playerDetailCarriesCurrentTeam() {
        val player = json.decodeFromString(PlayerDto.serializer(), Fixtures.read("player_485_detail.json"))
        assertEquals("Serral", player.tag)
        assertEquals(505, player.currentTeams.single().id)
        assertEquals("BASILISK", player.currentTeams.single().name)
        assertEquals(1869920L, player.totalEarnings)
        assertEquals(3797, app.aligulacandroid.domain.RatingScale.display(player.currentRating!!.rating))
    }
}
