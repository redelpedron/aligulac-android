package app.aligulacandroid.data.api

/**
 * search_serral, player_485_matches, periods_latest, rankings_live, team_505, h2h_49_485,
 * results_2026-11-13, events_list, event_159753_matches, predict_dual, predict_sebracket,
 * predict_proleague and teams_live are real API responses captured on 2026-11-14. problem_429 and
 * teams_synthetic (which adds an inactive team) are written from the
 * OpenAPI schema because no live sample exists yet; replace them when one does.
 * calendar_2026-12.xml is a trimmed capture of https://tl.net/calendar/xml/calendar.xml taken on
 * 2026-12-09 (fewer events, same markup).
 */
internal object Fixtures {
    fun read(name: String): String =
        requireNotNull(Fixtures::class.java.getResource("/fixtures/$name")) { "missing fixture $name" }
            .readText()
}
