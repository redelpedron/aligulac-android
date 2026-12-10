package app.aligulacandroid.domain

/** Group and bracket formats Aligulac can simulate. */
enum class PredictionFormat {
    DUAL,
    ROUND_ROBIN,
    BRACKET,
    PROLEAGUE,
}

/** A finished match entered into a prediction: [scoreA]–[scoreB] for the match called [matchId]. */
data class EnteredResult(val matchId: String, val scoreA: Int, val scoreB: Int)

/** Odds of a head-to-head match, with every possible final score. */
data class MatchPrediction(
    val probabilityA: Double,
    val probabilityB: Double,
    val outcomes: List<ScoreOutcome>,
)

data class ScoreOutcome(val scoreA: Int, val scoreB: Int, val probability: Double)

/** A player as shown in a simulation; id 0 is a bye. */
data class PredictedPlayer(val id: Int, val tag: String, val race: String)

/** Result of simulating a group, bracket or team match. Each format fills what it has. */
data class GroupPrediction(
    /** One row per player, with the chance of each finishing position, best finish first. */
    val standings: List<StandingRow>,
    /** The most likely result of every match in the simulation. */
    val likelyMatches: List<SimulatedMatch>,
    /** Matches whose players are known so far; entered results come back applied. */
    val openMatches: List<SimulatedMatch>,
    /** How the server handled each entered result. */
    val applied: List<AppliedResult>,
    /** Team odds, for the formats that have two teams. */
    val teamOdds: TeamOdds?,
)

data class StandingRow(val player: PredictedPlayer, val probabilities: List<Double>)

data class SimulatedMatch(
    val identifier: String,
    /** Where in the group or bracket the match is played. */
    val stage: String,
    val playerA: PredictedPlayer,
    val playerB: PredictedPlayer,
    val scoreA: Int,
    val scoreB: Int,
)

/** One entered result, and why it was not used when [ok] is false. */
data class AppliedResult(val id: String, val ok: Boolean, val skipped: String?)

data class TeamOdds(val teamA: Double, val draw: Double?, val teamB: Double)
