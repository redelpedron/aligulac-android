package app.aligulacandroid.data.repository

import app.aligulacandroid.data.api.AligulacJson
import app.aligulacandroid.data.api.SearchResultDto
import app.aligulacandroid.data.db.PeriodEntity
import app.aligulacandroid.domain.Period
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun periodKeepsWhatTheRankingsScreenShows() {
        val row = PeriodEntity(
            id = 437, startDate = "2026-11-01", endDate = "2026-11-15",
            computed = true, needsRecompute = false, numGames = 76, fetchedAt = 123,
        )
        assertEquals(Period(id = 437, startDate = "2026-11-01", endDate = "2026-11-15"), row.toDomain())
    }
}
