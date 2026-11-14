package app.aligulite.data.repository

import app.aligulite.data.db.CacheDao
import app.aligulite.data.db.CacheEntryEntity
import app.aligulite.data.db.MatchEntity
import app.aligulite.data.db.PeriodEntity
import app.aligulite.data.db.PlayerEntity
import app.aligulite.data.db.RankingEntryEntity
import app.aligulite.data.db.ResponseCacheEntity
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory stand-in for the Room DAO. The @Transaction methods are inherited unchanged, so the
 * repository's multi-step writes run exactly as written (just without atomicity).
 */
class FakeCacheDao : CacheDao() {
    val entries = ConcurrentHashMap<String, CacheEntryEntity>()
    val periods = ConcurrentHashMap<Int, PeriodEntity>()
    val players = ConcurrentHashMap<Int, PlayerEntity>()
    val rankings = ConcurrentHashMap<Pair<String, Int>, RankingEntryEntity>()
    val matches = ConcurrentHashMap<Long, MatchEntity>()
    val responses = ConcurrentHashMap<String, ResponseCacheEntity>()

    private val version = MutableStateFlow(0)
    private fun changed() {
        version.value += 1
    }

    fun rankingRows(filterKey: String): List<RankingEntryEntity> =
        rankings.values.filter { it.filterKey == filterKey }.sortedBy { it.listIndex }

    override suspend fun entry(cacheKey: String) = entries[cacheKey]
    override fun observeEntry(cacheKey: String): Flow<CacheEntryEntity?> = version.map { entries[cacheKey] }
    override suspend fun upsertEntry(entry: CacheEntryEntity) { entries[entry.cacheKey] = entry; changed() }
    override suspend fun deleteEntriesWithPrefix(prefix: String) { entries.keys.removeIf { it.startsWith(prefix) }; changed() }

    override suspend fun latestPeriod() = periods.values.maxByOrNull { it.id }
    override fun observeLatestPeriod(): Flow<PeriodEntity?> = version.map { periods.values.maxByOrNull { it.id } }
    override suspend fun upsertPeriod(period: PeriodEntity) { periods[period.id] = period; changed() }

    override fun observeRankings(filterKey: String): Flow<List<RankingEntryEntity>> = version.map { rankingRows(filterKey) }
    override suspend fun deleteRankings(filterKey: String) { rankings.keys.removeIf { it.first == filterKey }; changed() }
    override suspend fun deleteRankingRange(filterKey: String, from: Int, to: Int) {
        rankings.keys.removeIf { it.first == filterKey && it.second >= from && it.second < to }
        changed()
    }
    override suspend fun upsertRankings(rows: List<RankingEntryEntity>) {
        rows.forEach { rankings[it.filterKey to it.listIndex] = it }
        changed()
    }

    override suspend fun player(id: Int) = players[id]
    override fun observePlayer(id: Int): Flow<PlayerEntity?> = version.map { players[id] }
    override suspend fun upsertPlayer(player: PlayerEntity) { players[player.id] = player; changed() }
    override suspend fun insertPlayersIfAbsent(players: List<PlayerEntity>) {
        players.forEach { this.players.putIfAbsent(it.id, it) }
        changed()
    }
    override suspend fun updatePlayerIdentity(id: Int, tag: String, race: String, country: String?) {
        players.computeIfPresent(id) { _, p -> p.copy(tag = tag, race = race, country = country) }
        changed()
    }

    override fun observePlayerMatches(playerId: Int, limit: Int): Flow<List<MatchEntity>> = version.map {
        matches.values
            .filter { it.plaId == playerId || it.plbId == playerId }
            .sortedWith(compareByDescending<MatchEntity> { it.matchDate }.thenByDescending { it.id })
            .take(limit)
    }
    override suspend fun upsertMatches(matches: List<MatchEntity>) {
        matches.forEach { this.matches[it.id] = it }
        changed()
    }

    override suspend fun response(cacheKey: String) = responses[cacheKey]
    override suspend fun upsertResponse(response: ResponseCacheEntity) { responses[response.cacheKey] = response; changed() }
}
