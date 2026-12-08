package app.aligulacandroid.domain

import kotlin.math.roundToInt

/**
 * The API returns raw ratings (e.g. 2.7888). Aligulac's site shows them as (rating + 1) × 1000,
 * and versus-race ratings as the base rating plus that race's offset. Mirrors the legacy
 * ratscale / ratscalediff template filters.
 */
object RatingScale {
    fun display(rating: Double): Int = ((rating + 1.0) * 1_000).roundToInt()

    fun displayVersus(rating: Double, raceOffset: Double): Int = display(rating + raceOffset)

    fun displayDiff(diff: Double): Int = (diff * 1_000).roundToInt()
}
