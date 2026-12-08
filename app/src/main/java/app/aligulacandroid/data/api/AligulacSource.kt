package app.aligulacandroid.data.api

/** What the cache layer needs from the API; [AligulacApi] is the real one, tests use fakes. */
interface AligulacSource {
    suspend fun latestPeriod(): PeriodDto

    suspend fun rankings(
        period: Int? = null,
        race: String? = null,
        country: String? = null,
        matchup: String? = null,
        limit: Int = AligulacApi.RANKINGS_PAGE_SIZE,
        offset: Int = 0,
    ): RankingsPageDto

    /** [ids] uses the `id[in]` batch filter, so several players cost one request. */
    suspend fun players(
        query: String? = null,
        race: String? = null,
        country: String? = null,
        ids: Collection<Int>? = null,
        limit: Int = AligulacApi.DEFAULT_PAGE_SIZE,
        offset: Int = 0,
    ): Page<PlayerDto>

    suspend fun player(id: Int, expand: Set<PlayerExpand> = AligulacApi.DEFAULT_PLAYER_EXPAND): PlayerDto

    suspend fun playerMatches(id: Int, limit: Int = AligulacApi.DEFAULT_PAGE_SIZE, offset: Int = 0): Page<MatchDto>

    suspend fun search(query: String, limit: Int? = null): SearchResultDto

    suspend fun predictMatch(playerA: Int, playerB: Int, bestOf: Int): MatchPredictionDto

    /**
     * Matches between [playerA] and [playerB], newest first, with the all-time score line.
     * [after] is a previous page's [nextPageQuery]; empty for the first page.
     */
    suspend fun headToHead(
        playerA: Int,
        playerB: Int,
        limit: Int = AligulacApi.DEFAULT_PAGE_SIZE,
        after: Map<String, String> = emptyMap(),
    ): HeadToHeadDto

    /** Matches played on [date] (yyyy-MM-dd), grouped by event. */
    suspend fun resultsByDate(date: String): ResultsByDateDto

    suspend fun event(id: Int): EventDto

    /** Matches anywhere in the event's subtree, newest first; [after] as for [headToHead]. */
    suspend fun eventMatches(
        id: Int,
        limit: Int = AligulacApi.DEFAULT_PAGE_SIZE,
        after: Map<String, String> = emptyMap(),
    ): Page<MatchDto>

    /**
     * Simulate a group or bracket; [players] are in seed order, [bestOf] one value for every match,
     * [results] matches already played.
     */
    suspend fun predictGroup(
        format: PredictionFormat,
        players: List<Int>,
        bestOf: Int,
        results: List<EnteredResult> = emptyList(),
    ): GroupPredictionDto

    suspend fun teams(sort: TeamSort, limit: Int = AligulacApi.DEFAULT_PAGE_SIZE, offset: Int = 0): Page<TeamDto>

    /** Team with its current players and staff. */
    suspend fun team(id: Int): TeamDetailDto
}
