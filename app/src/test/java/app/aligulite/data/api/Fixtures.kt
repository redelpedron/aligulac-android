package app.aligulite.data.api

/**
 * search_serral, player_485_matches, periods_latest and rankings_live are real API responses
 * captured on 2026-11-14. problem_429 is written from the OpenAPI schema because no live
 * sample exists yet; replace it when one does.
 */
internal object Fixtures {
    fun read(name: String): String =
        requireNotNull(Fixtures::class.java.getResource("/fixtures/$name")) { "missing fixture $name" }
            .readText()
}
