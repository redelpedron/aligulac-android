package app.aligulacandroid.data.repository

import app.aligulacandroid.data.api.AligulacJson
import app.aligulacandroid.data.api.AppliedResultDto
import app.aligulacandroid.data.api.GroupPredictionDto
import app.aligulacandroid.data.api.MatchPredictionDto
import app.aligulacandroid.data.api.PlayerRefDto
import app.aligulacandroid.data.api.PredictionOutcomeDto
import app.aligulacandroid.data.api.SearchResultDto
import app.aligulacandroid.data.db.PeriodEntity
import app.aligulacandroid.domain.AppliedResult
import app.aligulacandroid.domain.MatchPrediction
import app.aligulacandroid.domain.Period
import app.aligulacandroid.domain.ScoreOutcome
import app.aligulacandroid.domain.TeamOdds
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
    fun periodKeepsWhatTheRankingsScreenShows() {
        val row = PeriodEntity(
            id = 437, startDate = "2026-11-01", endDate = "2026-11-15",
            computed = true, needsRecompute = false, numGames = 76, fetchedAt = 123,
        )
        assertEquals(Period(id = 437, startDate = "2026-11-01", endDate = "2026-11-15"), row.toDomain())
    }
}
