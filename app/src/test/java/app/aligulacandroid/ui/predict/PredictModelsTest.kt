package app.aligulacandroid.ui.predict

import app.aligulacandroid.data.api.AligulacJson
import app.aligulacandroid.data.api.GroupPredictionDto
import app.aligulacandroid.data.repository.toDomain
import app.aligulacandroid.domain.EnteredResult
import app.aligulacandroid.domain.GroupPrediction
import app.aligulacandroid.domain.TeamOdds
import app.aligulacandroid.ui.picker.PickedPlayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PredictModelsTest {
    private fun fixture(name: String): GroupPrediction = AligulacJson.decodeFromString(
        GroupPredictionDto.serializer(),
        requireNotNull(javaClass.getResource("/fixtures/$name")).readText(),
    ).toDomain()

    private fun p(id: Int) = PickedPlayer(id, "P$id", "Z")

    @Test
    fun dualTableUsesOrdinalPlaces() {
        val ui = fixture("predict_dual.json").toUi(PredictMode.DUAL)

        assertEquals(listOf("1st", "2nd", "3rd", "4th"), ui.columns)
        assertEquals("Serral", ui.rows.first().tag)
        assertEquals("55.8%", ui.rows.first().probabilities.first())
        assertEquals(5, ui.likely.size)
        assertNull(ui.teamOdds)
    }

    @Test
    fun bracketTableNamesTheRoundsPlayersWentOutIn() {
        val ui = fixture("predict_sebracket.json").toUi(PredictMode.BRACKET)

        assertEquals(listOf("Win", "Final", "Ro4"), ui.columns)
        assertEquals(listOf("Win", "Final", "Ro4", "Ro8", "Ro16"), placementColumns(PredictMode.BRACKET, 5))
    }

    @Test
    fun ordinalsPastThree() {
        assertEquals(listOf("1st", "2nd", "3rd", "4th", "5th", "6th", "7th", "8th"), placementColumns(PredictMode.ROUND_ROBIN, 8))
    }

    @Test
    fun proleagueShowsTeamOdds() {
        val ui = GroupPrediction(
            standings = emptyList(),
            likelyMatches = emptyList(),
            openMatches = emptyList(),
            applied = emptyList(),
            teamOdds = TeamOdds(teamA = 0.55, draw = 0.1, teamB = 0.35),
        ).toUi(PredictMode.PROLEAGUE)

        assertEquals("55.0%", ui.teamOdds?.teamA)
        assertEquals("10.0%", ui.teamOdds?.draw)
        assertEquals("35.0%", ui.teamOdds?.teamB)
        assertTrue(ui.rows.isEmpty())
    }

    @Test
    fun fieldSizesPerFormat() {
        assertFalse(PredictMode.DUAL.canGrow(4))
        assertFalse(PredictMode.DUAL.canShrink(4))
        assertEquals(16, PredictMode.BRACKET.grown(8))
        assertEquals(4, PredictMode.BRACKET.shrunk(8))
        assertFalse(PredictMode.BRACKET.canGrow(16))
        assertEquals(3, PredictMode.ROUND_ROBIN.shrunk(4))
        assertFalse(PredictMode.ROUND_ROBIN.canShrink(3))
        assertEquals(10, PredictMode.PROLEAGUE.grown(8))
        assertEquals("Team A · 2", PredictMode.PROLEAGUE.slotLabel(1, 8))
        assertEquals("Team B · 1", PredictMode.PROLEAGUE.slotLabel(4, 8))
        assertEquals("Seed 3", PredictMode.BRACKET.slotLabel(2, 8))
    }

    @Test
    fun resizingKeepsChosenPlayers() {
        val slots = listOf(p(1), null, p(3), p(4))
        assertEquals(listOf(p(1), null, p(3)), slots.resized(3))
        assertEquals(listOf(p(1), null, p(3), p(4), null, null), slots.resized(6))
    }

    @Test
    fun lineUpIsCompleteOnlyWhenFullAndDistinct() {
        assertTrue(listOf(p(1), p(2), p(3)).isComplete())
        assertFalse(listOf(p(1), null, p(3)).isComplete())
        assertFalse(listOf(p(1), p(1), p(3)).isComplete())
    }

    @Test
    fun possibleScoresPerBestOf() {
        assertEquals(listOf(1 to 0, 0 to 1), possibleScores(1))
        assertEquals(listOf(2 to 0, 2 to 1, 1 to 2, 0 to 2), possibleScores(3))
        assertEquals(8, possibleScores(7).size)
        assertEquals(4 to 0, possibleScores(7).first())
        assertEquals(0 to 4, possibleScores(7).last())
    }

    @Test
    fun openMatchesCarryWhatWasEntered() {
        val entered = listOf(EnteredResult("1", 2, 0))
        val ui = fixture("predict_dual.json").toUi(PredictMode.DUAL, entered)

        assertEquals(listOf("1", "2"), ui.openMatches.map { it.id })
        assertEquals(entered.single(), ui.openMatches[0].entered)
        assertNull(ui.openMatches[1].entered)
        assertEquals("Serral", ui.openMatches[0].aTag)
        assertTrue(ui.rejected.isEmpty())
    }
}
