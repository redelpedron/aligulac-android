package app.aligulacandroid.data.api

import app.aligulacandroid.domain.EnteredResult
import app.aligulacandroid.domain.PredictionFormat
import app.aligulacandroid.domain.RemoteDataException
import app.aligulacandroid.domain.TeamSort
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
) : AligulacSource {
    private val base = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"

    /** Newest computed period; cheap, and tells the cache whether ratings changed. */
    override suspend fun latestPeriod(): PeriodDto =
        get(PeriodDto.serializer(), "periods/latest")

    override suspend fun rankings(
        period: Int?,
        race: String?,
        country: String?,
        matchup: String?,
        limit: Int,
        offset: Int,
    ): RankingsPageDto = get(
        RankingsPageDto.serializer(), "rankings",
        "period" to period, "race" to race, "country" to country, "matchup" to matchup,
        "limit" to limit, "offset" to offset,
    )

    override suspend fun players(
        query: String?,
        race: String?,
        country: String?,
        limit: Int,
        offset: Int,
    ): Page<PlayerDto> = get(
        Page.serializer(PlayerDto.serializer()), "players",
        "q" to query, "race" to race, "country" to country,
        "limit" to limit, "offset" to offset,
    )

    override suspend fun player(id: Int, expand: Set<PlayerExpand>): PlayerDto = get(
        PlayerDto.serializer(), "players/$id",
        "expand" to expand.joinToString(",") { it.wire }.ifEmpty { null },
    )

    override suspend fun playerMatches(id: Int, limit: Int, offset: Int): Page<MatchDto> = get(
        Page.serializer(MatchDto.serializer()), "players/$id/matches",
        "limit" to limit, "offset" to offset,
    )

    override suspend fun search(query: String, limit: Int?): SearchResultDto = get(
        SearchResultDto.serializer(), "search",
        "q" to query, "limit" to limit,
    )

    override suspend fun predictMatch(playerA: Int, playerB: Int, bestOf: Int): MatchPredictionDto {
        require(bestOf > 0 && bestOf % 2 == 1) { "bestOf must be a positive odd number, was $bestOf" }
        return get(
            MatchPredictionDto.serializer(), "predictions/match",
            "players" to "$playerA,$playerB", "bo" to bestOf,
        )
    }

    override suspend fun headToHead(
        playerA: Int,
        playerB: Int,
        limit: Int,
        after: Map<String, String>,
    ): HeadToHeadDto = get(
        HeadToHeadDto.serializer(), "players/$playerA/vs/$playerB/matches",
        "limit" to limit, *after.asQuery(),
    )

    override suspend fun resultsByDate(date: String): ResultsByDateDto = get(
        ResultsByDateDto.serializer(), "results/by-date",
        "date" to date,
    )

    override suspend fun event(id: Int): EventDto = get(EventDto.serializer(), "events/$id")

    override suspend fun eventMatches(id: Int, limit: Int, after: Map<String, String>): Page<MatchDto> = get(
        Page.serializer(MatchDto.serializer()), "events/$id/matches",
        "limit" to limit, *after.asQuery(),
    )

    private fun Map<String, String>.asQuery(): Array<Pair<String, Any?>> =
        entries.map { (name, value) -> name to value }.toTypedArray()

    override suspend fun predictGroup(
        format: PredictionFormat,
        players: List<Int>,
        bestOf: Int,
        results: List<EnteredResult>,
    ): GroupPredictionDto {
        require(bestOf > 0 && bestOf % 2 == 1) { "bestOf must be a positive odd number, was $bestOf" }
        return get(
            GroupPredictionDto.serializer(), "predictions/${format.wire}",
            "players" to players.joinToString(","), "bo" to bestOf, "results" to results.toQueryValue(),
        )
    }

    override suspend fun teams(sort: TeamSort, limit: Int, offset: Int): Page<TeamDto> = get(
        Page.serializer(TeamDto.serializer()), "teams",
        "sort" to sort.wire, "limit" to limit, "offset" to offset,
    )

    override suspend fun team(id: Int): TeamDetailDto = get(
        TeamDetailDto.serializer(), "teams/$id",
        "expand" to "current_players,current_nonplayers",
    )

    override suspend fun ratingHistory(id: Int, limit: Int, offset: Int): RatingHistoryPageDto = get(
        RatingHistoryPageDto.serializer(), "players/$id/ratings",
        "limit" to limit, "offset" to offset,
    )

    override suspend fun periods(limit: Int, offset: Int): Page<PeriodDto> = get(
        Page.serializer(PeriodDto.serializer()), "periods",
        "limit" to limit, "offset" to offset,
    )

    override suspend fun eventChildren(id: Int): EventListDto = get(EventListDto.serializer(), "events/$id/children")

    override suspend fun hallOfFame(): HallOfFameDto = get(HallOfFameDto.serializer(), "records/hof")

    override suspend fun peakRecords(): PeakRecordsDto = get(PeakRecordsDto.serializer(), "records/race")

    override suspend fun ratingTrajectories(): RatingTrajectoriesDto =
        get(RatingTrajectoriesDto.serializer(), "records/history")

    override suspend fun earningsRanking(year: Int?, limit: Int, offset: Int): EarningsPageDto = get(
        EarningsPageDto.serializer(), "rankings/earnings",
        "year" to year, "limit" to limit, "offset" to offset,
    )

    override suspend fun transfers(): TransfersDto = get(TransfersDto.serializer(), "transfers")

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
                throw RemoteDataException.Network(e)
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
                    throw RemoteDataException.RateLimited(seconds)
                }
                response.code !in 200..299 ->
                    throw RemoteDataException.Http(response.code, parseProblem(response.body)?.title)
                else -> response.body
            }
        }

        return try {
            json.decodeFromString(deserializer, body)
        } catch (e: IllegalArgumentException) { // includes SerializationException
            throw RemoteDataException.Malformed(e)
        }
    }

    private fun parseProblem(body: String): ProblemDto? =
        runCatching { json.decodeFromString(ProblemDto.serializer(), body) }.getOrNull()

    companion object {
        private const val DEFAULT_RETRY_AFTER_SECONDS = 60L

        // Spaces as %20 rather than '+'; commas left readable (legal in a query, used by CSV params).
        // The charset-name overload on purpose: the Charset overload is API 33+ and this app runs on 24+.
        private fun encode(value: String): String =
            URLEncoder.encode(value, "UTF-8").replace("+", "%20").replace("%2C", ",")
    }
}
