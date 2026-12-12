package app.aligulacandroid.data.db

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

// The database is a disposable cache of API data: a schema change drops and refetches it.
// Anything the user creates (settings, favourites) lives in DataStore instead.
// Column names avoid SQLite keywords (key, end, match, rank...).

/** Bookkeeping for one cached request: when it was fetched and under which rating generation. */
@Entity(tableName = "cache_entry")
data class CacheEntryEntity(
    @PrimaryKey val cacheKey: String,
    val fetchedAt: Long,
    /** Rating generation the data was fetched under; null for data that doesn't depend on ratings. */
    val generation: String?,
    /** Server-side total for paged lists. */
    val total: Int?,
)

@Entity(tableName = "period")
data class PeriodEntity(
    @PrimaryKey val id: Int,
    val startDate: String?,
    val endDate: String?,
    val computed: Boolean,
    val needsRecompute: Boolean,
    val numGames: Int?,
    val fetchedAt: Long,
)

/**
 * A player as far as we know them. Rows created from match or ranking lists only fill the
 * identity columns; the rest arrive with the player's detail fetch and are never wiped by
 * later identity updates.
 */
@Entity(tableName = "player")
data class PlayerEntity(
    @PrimaryKey val id: Int,
    val tag: String,
    val race: String,
    val country: String?,
    val name: String? = null,
    /** Newline-separated. */
    val aliases: String = "",
    val rating: Double? = null,
    val ratingVsP: Double? = null,
    val ratingVsT: Double? = null,
    val ratingVsZ: Double? = null,
    val dev: Double? = null,
    val decay: Int? = null,
    val ratingPeriod: Int? = null,
    val totalEarnings: Long? = null,
    /** First current team, from the detail fetch. */
    val teamId: Int? = null,
    val teamName: String? = null,
    val position: Int? = null,
    val positionVsP: Int? = null,
    val positionVsT: Int? = null,
    val positionVsZ: Int? = null,
    /** The detail fetch's form block as JSON (see FormDto); null when there was none. */
    val formJson: String? = null,
    /** Past teams as a JSON list of TeamSpellDto; null before the detail fetch. */
    val pastTeamsJson: String? = null,
    val detailFetchedAt: Long? = null,
)

/** One row of a rankings list; [filterKey] identifies the race/country/matchup filter. */
@Entity(tableName = "ranking_entry", primaryKeys = ["filterKey", "listIndex"])
data class RankingEntryEntity(
    val filterKey: String,
    /** 0-based position in the filtered list. */
    val listIndex: Int,
    val listRank: Int,
    val overallPosition: Int?,
    val positionDelta: Int?,
    val playerId: Int,
    val tag: String,
    val race: String,
    val country: String?,
    val teamShortName: String?,
    val rating: Double,
    val ratingVsP: Double,
    val ratingVsT: Double,
    val ratingVsZ: Double,
    val dev: Double,
    val decay: Int,
    val displayRating: Int,
    val ratingDiff: Double?,
)

@Entity(tableName = "matches", indices = [Index("plaId"), Index("plbId"), Index("matchDate")])
data class MatchEntity(
    @PrimaryKey val id: Long,
    val matchDate: String,
    val period: Int,
    val plaId: Int,
    val plaTag: String,
    val plaRace: String,
    val plaCountry: String?,
    val plbId: Int,
    val plbTag: String,
    val plbRace: String,
    val plbCountry: String?,
    val sca: Int,
    val scb: Int,
    val rca: String,
    val rcb: String,
    val bestOf: Int?,
    val offline: Boolean,
    val game: String?,
    val eventId: Int?,
    val eventName: String?,
    val rtaRating: Double?,
    val rtaVsP: Double?,
    val rtaVsT: Double?,
    val rtaVsZ: Double?,
    val rtbRating: Double?,
    val rtbVsP: Double?,
    val rtbVsT: Double?,
    val rtbVsZ: Double?,
    val fetchedAt: Long,
)

/** One row of a team rankings list; [sortKey] is the server sort it was fetched with. */
@Entity(tableName = "team_ranking_entry", primaryKeys = ["sortKey", "listIndex"])
data class TeamRankingEntryEntity(
    val sortKey: String,
    /** 0-based position in the server's list, inactive teams included. */
    val listIndex: Int,
    val teamId: Int,
    val name: String,
    val shortName: String?,
    val active: Boolean,
    /** Raw mean rating; meaningless when [smallRoster] (the server sends a -10 sentinel). */
    val meanRating: Double?,
    val smallRoster: Boolean,
    val scoreAk: Double?,
    val scorePl: Double?,
    val numPlayers: Int?,
)

@Entity(tableName = "team")
data class TeamEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val shortName: String?,
    val active: Boolean,
    val meanRating: Double?,
    val smallRoster: Boolean,
    val scoreAk: Double?,
    val scorePl: Double?,
    val founded: String?,
    val disbanded: String?,
    val fetchedAt: Long,
)

/** A current member of a team; [playing] is false for coaches, managers and other staff. */
@Entity(tableName = "team_member", primaryKeys = ["teamId", "playerId"], indices = [Index("playerId")])
data class TeamMemberEntity(
    val teamId: Int,
    val playerId: Int,
    val tag: String,
    val race: String,
    val country: String?,
    val name: String?,
    val playing: Boolean,
    val since: String?,
)

/** Whole responses kept as JSON, for endpoints without a relational shape (search, predictions). */
@Entity(tableName = "response_cache")
data class ResponseCacheEntity(
    @PrimaryKey val cacheKey: String,
    val json: String,
    val fetchedAt: Long,
    val generation: String?,
)
