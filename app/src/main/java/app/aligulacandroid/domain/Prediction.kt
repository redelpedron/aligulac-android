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
