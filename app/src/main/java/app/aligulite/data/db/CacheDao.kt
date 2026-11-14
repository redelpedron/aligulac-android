package app.aligulite.data.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
abstract class CacheDao {

    // --- Request bookkeeping ---

    @Query("SELECT * FROM cache_entry WHERE cacheKey = :cacheKey")
    abstract suspend fun entry(cacheKey: String): CacheEntryEntity?

    @Query("SELECT * FROM cache_entry WHERE cacheKey = :cacheKey")
    abstract fun observeEntry(cacheKey: String): Flow<CacheEntryEntity?>

    @Upsert
    abstract suspend fun upsertEntry(entry: CacheEntryEntity)

    @Query("DELETE FROM cache_entry WHERE cacheKey LIKE :prefix || '%'")
    abstract suspend fun deleteEntriesWithPrefix(prefix: String)

    // --- Periods ---

    @Query("SELECT * FROM period ORDER BY id DESC LIMIT 1")
    abstract suspend fun latestPeriod(): PeriodEntity?

    @Query("SELECT * FROM period ORDER BY id DESC LIMIT 1")
    abstract fun observeLatestPeriod(): Flow<PeriodEntity?>

    @Upsert
    abstract suspend fun upsertPeriod(period: PeriodEntity)

    @Transaction
    open suspend fun storePeriod(period: PeriodEntity, entry: CacheEntryEntity) {
        upsertPeriod(period)
        upsertEntry(entry)
    }

    // --- Rankings ---

    @Query("SELECT * FROM ranking_entry WHERE filterKey = :filterKey ORDER BY listIndex")
    abstract fun observeRankings(filterKey: String): Flow<List<RankingEntryEntity>>

    @Query("DELETE FROM ranking_entry WHERE filterKey = :filterKey")
    abstract suspend fun deleteRankings(filterKey: String)

    @Query("DELETE FROM ranking_entry WHERE filterKey = :filterKey AND listIndex >= :from AND listIndex < :to")
    abstract suspend fun deleteRankingRange(filterKey: String, from: Int, to: Int)

    @Upsert
    abstract suspend fun upsertRankings(rows: List<RankingEntryEntity>)

    /**
     * Stores one fetched page. With [discardOtherPages] (the ratings changed since the other
     * pages were fetched) every other page of this list and its bookkeeping is dropped, so a
     * list never mixes two rating generations.
     */
    @Transaction
    open suspend fun replaceRankingPage(
        filterKey: String,
        from: Int,
        to: Int,
        rows: List<RankingEntryEntity>,
        entry: CacheEntryEntity,
        entryPrefix: String,
        discardOtherPages: Boolean,
    ) {
        if (discardOtherPages) {
            deleteRankings(filterKey)
            deleteEntriesWithPrefix(entryPrefix)
        } else {
            deleteRankingRange(filterKey, from, to)
        }
        upsertRankings(rows)
        upsertEntry(entry)
    }

    // --- Players ---

    @Query("SELECT * FROM player WHERE id = :id")
    abstract suspend fun player(id: Int): PlayerEntity?

    @Query("SELECT * FROM player WHERE id = :id")
    abstract fun observePlayer(id: Int): Flow<PlayerEntity?>

    @Upsert
    abstract suspend fun upsertPlayer(player: PlayerEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertPlayersIfAbsent(players: List<PlayerEntity>)

    @Query("UPDATE player SET tag = :tag, race = :race, country = :country WHERE id = :id")
    abstract suspend fun updatePlayerIdentity(id: Int, tag: String, race: String, country: String?)

    /** Adds unknown players and refreshes tag/race/country of known ones, keeping their details. */
    @Transaction
    open suspend fun upsertPlayerIdentities(players: List<PlayerEntity>) {
        insertPlayersIfAbsent(players)
        players.forEach { updatePlayerIdentity(it.id, it.tag, it.race, it.country) }
    }

    @Transaction
    open suspend fun storePlayerDetail(player: PlayerEntity, entry: CacheEntryEntity) {
        upsertPlayer(player)
        upsertEntry(entry)
    }

    // --- Matches ---

    @Query(
        "SELECT * FROM matches WHERE plaId = :playerId OR plbId = :playerId " +
            "ORDER BY matchDate DESC, id DESC LIMIT :limit",
    )
    abstract fun observePlayerMatches(playerId: Int, limit: Int): Flow<List<MatchEntity>>

    @Upsert
    abstract suspend fun upsertMatches(matches: List<MatchEntity>)

    @Transaction
    open suspend fun storeMatches(matches: List<MatchEntity>, players: List<PlayerEntity>, entry: CacheEntryEntity) {
        upsertPlayerIdentities(players)
        upsertMatches(matches)
        upsertEntry(entry)
    }

    // --- Whole responses ---

    @Query("SELECT * FROM response_cache WHERE cacheKey = :cacheKey")
    abstract suspend fun response(cacheKey: String): ResponseCacheEntity?

    @Upsert
    abstract suspend fun upsertResponse(response: ResponseCacheEntity)
}
