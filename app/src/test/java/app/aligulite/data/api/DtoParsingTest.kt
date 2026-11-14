package app.aligulite.data.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
    fun rankingsPageFromSchema() {
        val page = json.decodeFromString(RankingsPageDto.serializer(), Fixtures.read("rankings_synthetic.json"))

        assertEquals(2, page.data.size)
        assertEquals("Serral", page.data[0].player.tag)
        assertEquals(437, page.data[0].rating.period)
        // Optional rating fields absent on the second row fall back to defaults.
        assertNull(page.data[1].rating.devVsP)
        assertEquals(1, page.data[1].rating.decay)
        assertNotNull(page.period)
    }

    @Test
    fun problemBody() {
        val problem = json.decodeFromString(ProblemDto.serializer(), Fixtures.read("problem_429.json"))

        assertEquals(429, problem.status)
        assertEquals(30, problem.retryAfter)
        assertEquals("Too Many Requests", problem.title)
    }
}
