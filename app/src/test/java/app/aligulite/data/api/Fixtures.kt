package app.aligulite.data.api

/**
 * search_serral, player_485_matches and periods_latest are real API responses captured on
 * 2026-11-14. Files with "synthetic" in the name (and problem_429) are written from the
 * OpenAPI schema because no live sample exists yet; replace them when one does.
 */
internal object Fixtures {
    fun read(name: String): String =
        requireNotNull(Fixtures::class.java.getResource("/fixtures/$name")) { "missing fixture $name" }
            .readText()
}
