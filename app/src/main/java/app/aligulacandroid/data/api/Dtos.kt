package app.aligulacandroid.data.api

import app.aligulacandroid.domain.EnteredResult
import app.aligulacandroid.domain.PredictionFormat
import app.aligulacandroid.domain.TeamSort
import java.net.URLDecoder
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Wire models for the Aligulac NG API (openapi.json 1.0.0). Fields the spec marks optional, or
// that only appear with ?expand=, have defaults so a missing key never fails a whole page.

@OptIn(ExperimentalSerializationApi::class)
internal val AligulacJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}

@Serializable
data class PageMeta(
    val limit: Int = 0,
    val offset: Int = 0,
    val total: Int? = null,
    // next/prev are server paths (/aligulac/api/v1/...) that don't resolve against the public
    // base URL, so the client builds its own offsets instead of following them.
    val next: String? = null,
    val prev: String? = null,
)

/**
 * Query parameters of the server's [PageMeta.next] link (offset or cursor, whatever it uses),
 * minus `limit`; null on the last page. Following these keeps paging correct for both styles.
 */
fun PageMeta.nextPageQuery(): Map<String, String>? {
    val query = next?.substringAfter('?', "")?.takeIf { it.isNotEmpty() } ?: return null
    // The charset-name overload on purpose: the Charset overload is API 33+ and this app runs on 24+.
    return query.split('&')
        .mapNotNull { part ->
            val name = URLDecoder.decode(part.substringBefore('='), "UTF-8")
            if (name.isEmpty() || name == "limit") null
            else name to URLDecoder.decode(part.substringAfter('=', ""), "UTF-8")
        }
        .toMap()
        .takeIf { it.isNotEmpty() }
}

@Serializable
data class Page<T>(
    val data: List<T>,
    val page: PageMeta,
)

@Serializable
data class PlayerLiteDto(
    val id: Int,
    val tag: String,
    val race: String,
    val country: String? = null,
)

@Serializable
data class PlayerRefDto(
    val id: Int,
    val tag: String,
    val race: String = "",
)

@Serializable
data class EventRefDto(
    val id: Int,
    val fullname: String,
)

@Serializable
data class TeamRefDto(
    val id: Int,
    val name: String = "",
    val shortname: String? = null,
)

/** Raw rating values; see [app.aligulacandroid.domain.RatingScale] for the numbers Aligulac displays. */
@Serializable
data class RatingDto(
    val period: Int,
    val rating: Double,
    @SerialName("rating_vp") val ratingVsP: Double = 0.0,
    @SerialName("rating_vt") val ratingVsT: Double = 0.0,
    @SerialName("rating_vz") val ratingVsZ: Double = 0.0,
    val dev: Double,
    @SerialName("dev_vp") val devVsP: Double? = null,
    @SerialName("dev_vt") val devVsT: Double? = null,
    @SerialName("dev_vz") val devVsZ: Double? = null,
    val decay: Int = 0,
    @SerialName("tot_vp") val totalVsP: Double? = null,
    @SerialName("tot_vt") val totalVsT: Double? = null,
    @SerialName("tot_vz") val totalVsZ: Double? = null,
    val id: Long? = null,
    /** Server-computed (rating + 1) × 1000; present on rankings rows. */
    @SerialName("display_rating") val displayRating: Int? = null,
    val domination: Double? = null,
    val position: Int? = null,
    @SerialName("position_vp") val positionVsP: Int? = null,
    @SerialName("position_vt") val positionVsT: Int? = null,
    @SerialName("position_vz") val positionVsZ: Int? = null,
)

/** Rating snapshot attached to a match side; null when that side was unrated. */
@Serializable
data class MatchRatingDto(
    val id: Long,
    val rating: Double,
    @SerialName("rating_vp") val ratingVsP: Double = 0.0,
    @SerialName("rating_vt") val ratingVsT: Double = 0.0,
    @SerialName("rating_vz") val ratingVsZ: Double = 0.0,
    val dev: Double,
)

@Serializable
data class PlayerDto(
    val id: Int,
    val tag: String,
    val race: String,
    val country: String? = null,
    val name: String? = null,
    val aliases: List<String> = emptyList(),
    @SerialName("current_rating") val currentRating: RatingDto? = null,
    @SerialName("total_earnings") val totalEarnings: Long? = null,
    @SerialName("current_teams") val currentTeams: List<TeamRefDto> = emptyList(),
    /** Only with expand=past_teams. */
    @SerialName("past_teams") val pastTeams: List<TeamSpellDto> = emptyList(),
    /** Only with expand=form: recent wins and losses (games), overall and per matchup. */
    val form: FormDto? = null,
)

/** A stretch a player spent on a team. */
@Serializable
data class TeamSpellDto(
    val team: TeamRefDto,
    val start: String? = null,
    val end: String? = null,
)

@Serializable
data class WinLossDto(
    val w: Int = 0,
    val l: Int = 0,
)

/** Recent form, counted from [windowStart] to now. */
@Serializable
data class FormDto(
    val overall: WinLossDto? = null,
    val vp: WinLossDto? = null,
    val vt: WinLossDto? = null,
    val vz: WinLossDto? = null,
    @SerialName("window_start") val windowStart: String? = null,
)

/**
 * /players/{id}/ratings: one rating per period the player was rated in, oldest first. The page
 * block is optional here so a response without one still parses (the history is then complete).
 */
@Serializable
data class RatingHistoryPageDto(
    val data: List<RatingDto> = emptyList(),
    val page: PageMeta? = null,
)

@Serializable
data class MatchDto(
    val id: Long,
    val date: String,
    val period: Int,
    val pla: PlayerLiteDto,
    val plb: PlayerLiteDto,
    val sca: Int,
    val scb: Int,
    /** Race each side played in this match (may differ from the player's listed race). */
    val rca: String,
    val rcb: String,
    val bestof: Int? = null,
    val offline: Boolean = false,
    val game: String? = null,
    val treated: Boolean = true,
    val eventobj: EventRefDto? = null,
    val rta: MatchRatingDto? = null,
    val rtb: MatchRatingDto? = null,
)

@Serializable
data class PeriodDto(
    val id: Int,
    val start: String? = null,
    val end: String? = null,
    val computed: Boolean = true,
    @SerialName("needs_recompute") val needsRecompute: Boolean = false,
    @SerialName("num_games") val numGames: Int? = null,
    @SerialName("num_newplayers") val numNewPlayers: Int? = null,
    @SerialName("num_retplayers") val numReturningPlayers: Int? = null,
    @SerialName("dom_p") val dominanceP: Double? = null,
    @SerialName("dom_t") val dominanceT: Double? = null,
    @SerialName("dom_z") val dominanceZ: Double? = null,
)

/** Previous period's standing, for movement arrows. */
@Serializable
data class RankingPrevDto(
    val position: Int? = null,
    val rating: Double? = null,
    @SerialName("rating_vp") val ratingVsP: Double? = null,
    @SerialName("rating_vt") val ratingVsT: Double? = null,
    @SerialName("rating_vz") val ratingVsZ: Double? = null,
)

@Serializable
data class RankingRowDto(
    /** 1-based position on the requested list (filters applied). */
    val rank: Int,
    val player: PlayerLiteDto,
    val rating: RatingDto,
    /** Position on the overall list. */
    val position: Int? = null,
    @SerialName("position_delta") val positionDelta: Int? = null,
    @SerialName("rating_diff") val ratingDiff: Double? = null,
    val prev: RankingPrevDto? = null,
    val team: TeamRefDto? = null,
)

@Serializable
data class RankingsPageDto(
    val data: List<RankingRowDto>,
    val page: PageMeta,
    /** The period these rankings belong to; same shape as /periods/latest. */
    val period: PeriodDto? = null,
)

@Serializable
data class SearchPlayerDto(
    val id: Int,
    val tag: String,
    val race: String,
    val country: String? = null,
    val name: String? = null,
    val aliases: List<String> = emptyList(),
    val teams: List<TeamRefDto> = emptyList(),
)

/** /search is not wrapped in the {data, page} envelope. */
@Serializable
data class SearchResultDto(
    val query: String = "",
    val players: List<SearchPlayerDto> = emptyList(),
    val teams: List<TeamRefDto> = emptyList(),
    val events: List<EventRefDto> = emptyList(),
)

@Serializable
data class PredictionOutcomeDto(
    val prob: Double,
    val sca: Int,
    val scb: Int,
)

@Serializable
data class MatchPredictionDto(
    val players: List<PlayerRefDto>,
    val proba: Double,
    val probb: Double,
    val bo: List<Int> = emptyList(),
    val format: String? = null,
    val outcomes: List<PredictionOutcomeDto> = emptyList(),
    val rta: Double? = null,
    val rtb: Double? = null,
    val scores: List<Int> = emptyList(),
)

/** One player's chances of each finishing position, best finish first. */
@Serializable
data class StandingRowDto(
    val player: PlayerRefDto,
    val probs: List<Double> = emptyList(),
)

/** A match in a simulated group or bracket; in `meanres` the score is the most likely result. */
@Serializable
data class MatchNodeDto(
    val identifier: String = "",
    @SerialName("event_text") val eventText: String = "",
    val pla: PlayerRefDto,
    val plb: PlayerRefDto,
    @SerialName("score_a") val scoreA: Int = 0,
    @SerialName("score_b") val scoreB: Int = 0,
    val fixed: Boolean = false,
)

/** How the server handled one entered result; [skipped] says why when [ok] is false. */
@Serializable
data class AppliedResultDto(
    val id: String,
    val a: Int = 0,
    val b: Int = 0,
    val ok: Boolean = true,
    val skipped: String? = null,
)

/**
 * Shared shape of the dual, round-robin, single-elimination and proleague predictions: each
 * format fills the fields it uses (proleague has team odds instead of a standings table).
 */
@Serializable
data class GroupPredictionDto(
    val format: String = "",
    val bo: List<Int> = emptyList(),
    val table: List<StandingRowDto> = emptyList(),
    val meanres: List<MatchNodeDto> = emptyList(),
    /** Matches whose players are known so far; entered results come back with fixed = true. */
    val matches: List<MatchNodeDto> = emptyList(),
    val applied: List<AppliedResultDto> = emptyList(),
    val nrounds: Int? = null,
    val proba: Double? = null,
    val probb: Double? = null,
    @SerialName("prob_draw") val probDraw: Double? = null,
)

/** The `results` query value: "id:a-b,…" in identifier order (ids may contain dashes; the last colon splits). */
fun List<EnteredResult>.toQueryValue(): String? =
    sortedBy { it.matchId }.joinToString(",") { "${it.matchId}:${it.scoreA}-${it.scoreB}" }.ifEmpty { null }

/** The `{format}` path segment of /predictions/{format}. */
internal val PredictionFormat.wire: String
    get() = when (this) {
        PredictionFormat.DUAL -> "dual"
        PredictionFormat.ROUND_ROBIN -> "rrgroup"
        PredictionFormat.BRACKET -> "sebracket"
        PredictionFormat.PROLEAGUE -> "proleague"
    }

/** RFC 7807 problem body. */
@Serializable
data class ProblemDto(
    val type: String? = null,
    val title: String? = null,
    val status: Int? = null,
    val detail: String? = null,
    @SerialName("retry_after") val retryAfter: Int? = null,
    @SerialName("request_id") val requestId: String? = null,
)

/** Player as embedded in head-to-head responses. */
@Serializable
data class H2HPlayerDto(
    val id: Int,
    val tag: String,
    val race: String,
    val country: String? = null,
    val name: String? = null,
    @SerialName("display_name") val displayName: String? = null,
)

@Serializable
data class H2HSummaryDto(
    @SerialName("matches_a") val matchesA: Int = 0,
    @SerialName("matches_b") val matchesB: Int = 0,
    @SerialName("games_a") val gamesA: Int = 0,
    @SerialName("games_b") val gamesB: Int = 0,
)

/** /players/{a}/vs/{b}/matches: the match page plus both players and the overall score line. */
@Serializable
data class HeadToHeadDto(
    val data: List<MatchDto>,
    val page: PageMeta,
    @SerialName("player_a") val playerA: H2HPlayerDto,
    @SerialName("player_b") val playerB: H2HPlayerDto,
    val summary: H2HSummaryDto = H2HSummaryDto(),
)

/** One event's matches within /results/by-date. */
@Serializable
data class ResultsEventGroupDto(
    val event: EventRefDto,
    val matches: List<MatchDto> = emptyList(),
)

/** /results/by-date: a day's matches grouped by event, with the neighbouring days that have results. */
@Serializable
data class ResultsByDateDto(
    val date: String,
    val events: List<ResultsEventGroupDto> = emptyList(),
    @SerialName("match_count") val matchCount: Int = 0,
    @SerialName("prev_date") val prevDate: String? = null,
    @SerialName("next_date") val nextDate: String? = null,
)

/** A node of Aligulac's event tree (category, event or round). */
@Serializable
data class EventDto(
    val id: Int,
    val name: String = "",
    val fullname: String,
    val type: String? = null,
    val category: String? = null,
    val parent: Int? = null,
    val prizepool: Boolean? = null,
    val earliest: String? = null,
    val latest: String? = null,
)

/** A team in /teams lists. Score fields are null for teams Aligulac doesn't score. */
@Serializable
data class TeamDto(
    val id: Int,
    val name: String,
    val shortname: String? = null,
    val active: Boolean = true,
    /** Raw mean rating of the top players; -10 when [smallRoster] (fewer than 5 rated players). */
    val meanrating: Double? = null,
    val scoreak: Double? = null,
    val scorepl: Double? = null,
    @SerialName("small_roster") val smallRoster: Boolean = false,
    val founded: String? = null,
    val disbanded: String? = null,
    @SerialName("num_players") val numPlayers: Int? = null,
)

@Serializable
data class TeamMemberPlayerDto(
    val id: Int,
    val tag: String,
    val race: String,
    val country: String? = null,
    val name: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("has_current_rating") val hasCurrentRating: Boolean = false,
)

@Serializable
data class TeamMemberDto(
    val player: TeamMemberPlayerDto,
    val playing: Boolean = true,
    val current: Boolean = true,
    val start: String? = null,
    val end: String? = null,
)

/** /teams/{id}; the member lists only appear when requested with ?expand=. */
@Serializable
data class TeamDetailDto(
    val id: Int,
    val name: String,
    val shortname: String? = null,
    val active: Boolean = true,
    val meanrating: Double? = null,
    val scoreak: Double? = null,
    val scorepl: Double? = null,
    @SerialName("small_roster") val smallRoster: Boolean = false,
    val founded: String? = null,
    val disbanded: String? = null,
    @SerialName("current_players") val currentPlayers: List<TeamMemberDto> = emptyList(),
    @SerialName("current_nonplayers") val currentNonPlayers: List<TeamMemberDto> = emptyList(),
)

/** The server-side sort key for /teams (all descending). */
internal val TeamSort.wire: String
    get() = when (this) {
        TeamSort.ALL_KILL -> "-ak"
        TeamSort.PROLEAGUE -> "-pl"
        TeamSort.RATING -> "-rt"
    }

enum class PlayerExpand(val wire: String) {
    CURRENT_RATING("current_rating"),
    CURRENT_TEAMS("current_teams"),
    PAST_TEAMS("past_teams"),
    ALIASES("aliases"),
    TOTAL_EARNINGS("total_earnings"),
    FORM("form"),
}

/** Direct children of an event (/events/{id}/children); not paged. */
@Serializable
data class EventListDto(
    val data: List<EventDto> = emptyList(),
)

@Serializable
data class PeriodSpanDto(
    val period: Int,
    val start: String? = null,
    val end: String? = null,
)

/** /records/hof: players ranked by accumulated domination. */
@Serializable
data class HallOfFameRowDto(
    val rank: Int,
    val player: PlayerLiteDto,
    @SerialName("dom_val") val domination: Double = 0.0,
    @SerialName("dom_start") val start: PeriodSpanDto? = null,
    @SerialName("dom_end") val end: PeriodSpanDto? = null,
)

@Serializable
data class HallOfFameDto(
    val data: List<HallOfFameRowDto> = emptyList(),
)

/** One of the highest ratings ever reached, overall or against one race. */
@Serializable
data class PeakRecordDto(
    val player: PlayerLiteDto,
    @SerialName("display_value") val displayValue: Int,
    val period: Int,
    @SerialName("period_end") val periodEnd: String? = null,
)

/** /records/race: the top peaks overall and in each matchup. */
@Serializable
data class PeakRecordsDto(
    val overall: List<PeakRecordDto> = emptyList(),
    val vp: List<PeakRecordDto> = emptyList(),
    val vt: List<PeakRecordDto> = emptyList(),
    val vz: List<PeakRecordDto> = emptyList(),
)

@Serializable
data class HistoryPointDto(
    val period: Int,
    @SerialName("display_rating") val displayRating: Int,
    val date: String? = null,
)

/** One player of /records/history: their peak and their whole rating curve. */
@Serializable
data class RatingTrajectoryDto(
    val player: PlayerLiteDto,
    @SerialName("peak_display_rating") val peakDisplayRating: Int,
    val ratings: List<HistoryPointDto> = emptyList(),
)

@Serializable
data class RatingTrajectoriesDto(
    val data: List<RatingTrajectoryDto> = emptyList(),
)

@Serializable
data class EarningsRowDto(
    val rank: Int,
    val player: PlayerLiteDto,
    @SerialName("total_usd") val totalUsd: Double = 0.0,
)

@Serializable
data class EarningsSummaryDto(
    val players: Int? = null,
    @SerialName("total_usd") val totalUsd: Double? = null,
)

/** /rankings/earnings: prize money won, all time or in one year, converted to US dollars. */
@Serializable
data class EarningsPageDto(
    val data: List<EarningsRowDto> = emptyList(),
    val page: PageMeta = PageMeta(),
    val summary: EarningsSummaryDto? = null,
)

/** One roster change in /transfers. */
@Serializable
data class TransferDto(
    val player: PlayerLiteDto,
    val date: String? = null,
    val joined: List<TeamRefDto> = emptyList(),
    val left: List<TeamRefDto> = emptyList(),
)

@Serializable
data class TransfersDto(
    val data: List<TransferDto> = emptyList(),
)
