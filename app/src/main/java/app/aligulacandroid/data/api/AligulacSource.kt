package app.aligulacandroid.data.api

import app.aligulacandroid.domain.EnteredResult
import app.aligulacandroid.domain.PredictionFormat
import app.aligulacandroid.domain.TeamSort

/** What the cache layer needs from the API; [AligulacApi] is the real one, tests use fakes. */
interface AligulacSource {
    suspend fun latestPeriod(): PeriodDto

    suspend fun rankings(
        period: Int? = null,
        race: String? = null,
        country: String? = null,
        matchup: String? = null,
        limit: Int = AligulacSource.RANKINGS_PAGE_SIZE,
        offset: Int = 0,
    ): RankingsPageDto

    /**
     * Player list. There is no batch lookup by id: the server ignores `id[in]` and returns the
     * whole list, so fetching several known players costs one [player] call each.
     */
    suspend fun players(
        query: String? = null,
        race: String? = null,
        country: String? = null,
        limit: Int = AligulacSource.DEFAULT_PAGE_SIZE,
        offset: Int = 0,
    ): Page<PlayerDto>

    suspend fun player(id: Int, expand: Set<PlayerExpand> = AligulacSource.DEFAULT_PLAYER_EXPAND): PlayerDto

    suspend fun playerMatches(id: Int, limit: Int = AligulacSource.DEFAULT_PAGE_SIZE, offset: Int = 0): Page<MatchDto>

    suspend fun search(query: String, limit: Int? = null): SearchResultDto

    suspend fun predictMatch(playerA: Int, playerB: Int, bestOf: Int): MatchPredictionDto

    /**
     * Matches between [playerA] and [playerB], newest first, with the all-time score line.
     * [after] is a previous page's [nextPageQuery]; empty for the first page.
     */
    suspend fun headToHead(
        playerA: Int,
        playerB: Int,
        limit: Int = AligulacSource.DEFAULT_PAGE_SIZE,
        after: Map<String, String> = emptyMap(),
    ): HeadToHeadDto

    /** Matches played on [date] (yyyy-MM-dd), grouped by event. */
    suspend fun resultsByDate(date: String): ResultsByDateDto

    suspend fun event(id: Int): EventDto

    /** Matches anywhere in the event's subtree, newest first; [after] as for [headToHead]. */
    suspend fun eventMatches(
        id: Int,
        limit: Int = AligulacSource.DEFAULT_PAGE_SIZE,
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

    suspend fun teams(sort: TeamSort, limit: Int = AligulacSource.DEFAULT_PAGE_SIZE, offset: Int = 0): Page<TeamDto>

    /** Team with its current players and staff. */
    suspend fun team(id: Int): TeamDetailDto

    companion object {
        const val DEFAULT_PAGE_SIZE = 50

        /** The server pages rankings in 40s, matching the website. */
        const val RANKINGS_PAGE_SIZE = 40

        val DEFAULT_PLAYER_EXPAND: Set<PlayerExpand> =
            setOf(
                PlayerExpand.CURRENT_RATING,
                PlayerExpand.CURRENT_TEAMS,
                PlayerExpand.ALIASES,
                PlayerExpand.TOTAL_EARNINGS,
            )
    }
}
