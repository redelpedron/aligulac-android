package app.aligulite.data.api

import java.io.IOException
import java.net.URLEncoder
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json

/**
 * Client for the Aligulac NG API. Reads are anonymous; [token] (an `alg:` bearer token) only
 * raises rate limits. Every call goes through one shared [RequestGate].
 */
class AligulacApi(
    private val transport: HttpTransport,
    baseUrl: String,
    private val token: String?,
    private val userAgent: String,
    private val gate: RequestGate = RequestGate(),
    private val json: Json = AligulacJson,
) {
    private val base = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"

    /** Newest computed period; cheap, and tells the cache whether ratings changed. */
    suspend fun latestPeriod(): PeriodDto =
        get(PeriodDto.serializer(), "periods/latest")

    suspend fun rankings(
        period: Int? = null,
        race: String? = null,
        country: String? = null,
        matchup: String? = null,
        limit: Int = RANKINGS_PAGE_SIZE,
        offset: Int = 0,
    ): RankingsPageDto = get(
        RankingsPageDto.serializer(), "rankings",
        "period" to period, "race" to race, "country" to country, "matchup" to matchup,
        "limit" to limit, "offset" to offset,
    )

    /** [ids] uses the `id[in]` batch filter, so several players cost one request. */
    suspend fun players(
        query: String? = null,
        race: String? = null,
        country: String? = null,
        ids: Collection<Int>? = null,
        limit: Int = DEFAULT_PAGE_SIZE,
        offset: Int = 0,
    ): Page<PlayerDto> = get(
        Page.serializer(PlayerDto.serializer()), "players",
        "q" to query, "race" to race, "country" to country,
        "id[in]" to ids?.takeIf { it.isNotEmpty() }?.joinToString(","),
        "limit" to limit, "offset" to offset,
    )

    suspend fun player(
        id: Int,
        expand: Set<PlayerExpand> = setOf(PlayerExpand.CURRENT_RATING, PlayerExpand.ALIASES, PlayerExpand.TOTAL_EARNINGS),
    ): PlayerDto = get(
        PlayerDto.serializer(), "players/$id",
        "expand" to expand.joinToString(",") { it.wire }.ifEmpty { null },
    )

    suspend fun playerMatches(id: Int, limit: Int = DEFAULT_PAGE_SIZE, offset: Int = 0): Page<MatchDto> = get(
        Page.serializer(MatchDto.serializer()), "players/$id/matches",
        "limit" to limit, "offset" to offset,
    )

    suspend fun search(query: String, limit: Int? = null): SearchResultDto = get(
        SearchResultDto.serializer(), "search",
        "q" to query, "limit" to limit,
    )

    suspend fun predictMatch(playerA: Int, playerB: Int, bestOf: Int): MatchPredictionDto {
        require(bestOf > 0 && bestOf % 2 == 1) { "bestOf must be a positive odd number, was $bestOf" }
        return get(
            MatchPredictionDto.serializer(), "predictions/match",
            "players" to "$playerA,$playerB", "bo" to bestOf,
        )
    }

    internal fun url(path: String, query: List<Pair<String, Any?>>): String {
        val params = query
            .filter { it.second != null }
            .joinToString("&") { (name, value) -> "${encode(name)}=${encode(value.toString())}" }
        return base + path + if (params.isEmpty()) "" else "?$params"
    }

    private suspend fun <T> get(
        deserializer: DeserializationStrategy<T>,
        path: String,
        vararg query: Pair<String, Any?>,
    ): T {
        val url = url(path, query.asList())
        val headers = buildMap {
            put("Accept", "application/json")
            put("User-Agent", userAgent)
            if (!token.isNullOrBlank()) put("Authorization", "Bearer $token")
        }

        val body = gate.withPermit {
            val response = try {
                transport.get(url, headers)
            } catch (e: IOException) {
                throw AligulacApiException.Network(e)
            }
            gate.recordRateLimit(
                remaining = response.header("RateLimit-Remaining")?.trim()?.toIntOrNull(),
                resetSeconds = response.header("RateLimit-Reset")?.trim()?.toLongOrNull(),
            )
            when {
                response.code == 429 -> {
                    val seconds = response.header("Retry-After")?.trim()?.toLongOrNull()
                        ?: parseProblem(response.body)?.retryAfter?.toLong()
                        ?: DEFAULT_RETRY_AFTER_SECONDS
                    gate.recordRetryAfter(seconds)
                    throw AligulacApiException.RateLimited(seconds)
                }
                response.code !in 200..299 ->
                    throw AligulacApiException.Http(response.code, parseProblem(response.body))
                else -> response.body
            }
        }

        return try {
            json.decodeFromString(deserializer, body)
        } catch (e: IllegalArgumentException) { // includes SerializationException
            throw AligulacApiException.Malformed(e)
        }
    }

    private fun parseProblem(body: String): ProblemDto? =
        runCatching { json.decodeFromString(ProblemDto.serializer(), body) }.getOrNull()

    companion object {
        const val DEFAULT_PAGE_SIZE = 50
        /** The server pages rankings in 40s, matching the website. */
        const val RANKINGS_PAGE_SIZE = 40
        private const val DEFAULT_RETRY_AFTER_SECONDS = 60L

        // Spaces as %20 rather than '+'; commas left readable (legal in a query, used by CSV params).
        private fun encode(value: String): String =
            URLEncoder.encode(value, Charsets.UTF_8).replace("+", "%20").replace("%2C", ",")
    }
}
