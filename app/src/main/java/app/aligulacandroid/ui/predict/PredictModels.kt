package app.aligulacandroid.ui.predict

import androidx.annotation.StringRes
import app.aligulacandroid.R
import app.aligulacandroid.domain.Display
import app.aligulacandroid.domain.EnteredResult
import app.aligulacandroid.domain.GroupPrediction
import app.aligulacandroid.domain.PredictionFormat
import app.aligulacandroid.ui.picker.PickedPlayer
import app.aligulacandroid.ui.text.UiText

/** What the Predict tab can simulate, with the field sizes each format accepts. */
enum class PredictMode(@StringRes val label: Int, val format: PredictionFormat?, val sizes: List<Int>, val defaultSize: Int) {
    /** Two players; handled by the head-to-head screen, which already predicts. */
    MATCH(R.string.predict_mode_match, null, listOf(2), 2),
    DUAL(R.string.predict_mode_dual, PredictionFormat.DUAL, listOf(4), 4),
    ROUND_ROBIN(R.string.predict_mode_round_robin, PredictionFormat.ROUND_ROBIN, (3..8).toList(), 4),
    BRACKET(R.string.predict_mode_bracket, PredictionFormat.BRACKET, listOf(4, 8, 16), 8),
    /** Even field: the first half is team A, the second half team B. */
    PROLEAGUE(R.string.predict_mode_proleague, PredictionFormat.PROLEAGUE, (2..7).map { it * 2 }, 8);

    fun canGrow(size: Int) = sizes.any { it > size }

    fun canShrink(size: Int) = sizes.any { it < size }

    fun grown(size: Int) = sizes.firstOrNull { it > size } ?: size

    fun shrunk(size: Int) = sizes.lastOrNull { it < size } ?: size

    /** Label for slot [index] in a field of [size]. */
    fun slotLabel(index: Int, size: Int): UiText = when (this) {
        PROLEAGUE -> if (index < size / 2) {
            UiText.of(R.string.predict_slot_team_a, index + 1)
        } else {
            UiText.of(R.string.predict_slot_team_b, index - size / 2 + 1)
        }
        MATCH -> UiText.of(if (index == 0) R.string.predict_slot_player_a else R.string.predict_slot_player_b)
        else -> UiText.of(R.string.predict_slot_seed, index + 1)
    }
}

/** Keeps the players already chosen when the field grows or shrinks. */
fun List<PickedPlayer?>.resized(size: Int): List<PickedPlayer?> =
    take(size) + List((size - this.size).coerceAtLeast(0)) { null }

/** Every slot filled, nobody twice. */
fun List<PickedPlayer?>.isComplete(): Boolean =
    all { it != null } && mapNotNull { it?.id }.toSet().size == size

data class PlacementRowUi(val playerId: Int, val tag: String, val race: String, val probabilities: List<String>)

data class LikelyMatchUi(
    val stage: String,
    val aTag: String,
    val aRace: String,
    val bTag: String,
    val bRace: String,
    val scoreA: Int,
    val scoreB: Int,
)

/** A match whose players are known, offered for entering its result. */
data class OpenMatchUi(
    val id: String,
    val stage: String,
    val aTag: String,
    val aRace: String,
    val bTag: String,
    val bRace: String,
    /** The result the user entered, if any. */
    val entered: EnteredResult?,
)

data class TeamOddsUi(val teamA: String, val draw: String?, val teamB: String)

data class GroupPredictionUi(
    val columns: List<UiText>,
    val rows: List<PlacementRowUi>,
    val teamOdds: TeamOddsUi?,
    val likely: List<LikelyMatchUi>,
    val openMatches: List<OpenMatchUi> = emptyList(),
    /** Entered results the server couldn't use, with its reason. */
    val rejected: List<UiText> = emptyList(),
)

/** Every final score of a best-of-[bestOf], A's wins first (biggest margin first), then B's. */
fun possibleScores(bestOf: Int): List<Pair<Int, Int>> {
    val needed = (bestOf + 1) / 2
    val aWins = (0 until needed).map { needed to it }
    val bWins = (needed - 1 downTo 0).map { it to needed }
    return aWins + bWins
}

/** Column headings for a standings table whose rows hold [count] probabilities. */
fun placementColumns(mode: PredictMode, count: Int): List<UiText> = List(count) { i ->
    if (mode == PredictMode.BRACKET) {
        // Best finish first: champion, runner-up, then the round each player went out in.
        when (i) {
            0 -> UiText.of(R.string.placement_win)
            1 -> UiText.of(R.string.placement_final)
            else -> UiText.of(R.string.placement_round_of, 1 shl i)
        }
    } else {
        ordinal(i + 1)
    }
}

/**
 * "1st", "2nd", "3rd", "4th" in English. The four strings let English pick its suffix; other
 * languages give all four the same pattern where they need no such choice.
 */
private fun ordinal(n: Int): UiText = UiText.of(
    when {
        n % 100 in 11..13 -> R.string.ordinal_other
        n % 10 == 1 -> R.string.ordinal_one
        n % 10 == 2 -> R.string.ordinal_two
        n % 10 == 3 -> R.string.ordinal_few
        else -> R.string.ordinal_other
    },
    n,
)

fun GroupPrediction.toUi(mode: PredictMode, entered: List<EnteredResult> = emptyList()): GroupPredictionUi {
    val byId = entered.associateBy { it.matchId }
    val width = standings.maxOfOrNull { it.probabilities.size } ?: 0
    return GroupPredictionUi(
        columns = placementColumns(mode, width),
        rows = standings.map { row ->
            PlacementRowUi(row.player.id, row.player.tag, row.player.race, row.probabilities.map(Display::percent))
        },
        teamOdds = teamOdds?.let {
            TeamOddsUi(Display.percent(it.teamA), it.draw?.let(Display::percent), Display.percent(it.teamB))
        },
        likely = likelyMatches.map {
            LikelyMatchUi(it.stage, it.playerA.tag, it.playerA.race, it.playerB.tag, it.playerB.race, it.scoreA, it.scoreB)
        },
        openMatches = openMatches
            .filter { it.playerA.id != 0 && it.playerB.id != 0 } // skip byes
            .map {
                OpenMatchUi(it.identifier, it.stage, it.playerA.tag, it.playerA.race, it.playerB.tag, it.playerB.race, byId[it.identifier])
            },
        rejected = applied.filter { !it.ok }.map {
            // The server's reason is its own words, shown as sent.
            UiText.of(R.string.predict_result_rejected, it.id, it.skipped?.let(UiText::Raw) ?: UiText.of(R.string.predict_not_applied))
        },
    )
}
