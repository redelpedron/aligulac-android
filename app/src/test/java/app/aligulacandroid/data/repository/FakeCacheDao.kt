package app.aligulacandroid.data.repository

import app.aligulacandroid.data.db.CacheDao
import app.aligulacandroid.data.db.CacheEntryEntity
import app.aligulacandroid.data.db.MatchEntity
import app.aligulacandroid.data.db.PeriodEntity
import app.aligulacandroid.data.db.PlayerEntity
import app.aligulacandroid.data.db.RankingEntryEntity
import app.aligulacandroid.data.db.ResponseCacheEntity
import app.aligulacandroid.data.db.TeamEntity
import app.aligulacandroid.data.db.TeamMemberEntity
import app.aligulacandroid.data.db.TeamRankingEntryEntity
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
    val teamRankings = ConcurrentHashMap<Pair<String, Int>, TeamRankingEntryEntity>()
    val teams = ConcurrentHashMap<Int, TeamEntity>()
    val teamMembers = ConcurrentHashMap<Pair<Int, Int>, TeamMemberEntity>()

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

    override fun observePlayers(ids: List<Int>): Flow<List<PlayerEntity>> = version.map { ids.mapNotNull { players[it] } }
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

    fun teamRankingRows(sortKey: String): List<TeamRankingEntryEntity> =
        teamRankings.values.filter { it.sortKey == sortKey }.sortedBy { it.listIndex }

    fun members(teamId: Int): List<TeamMemberEntity> = teamMembers.values.filter { it.teamId == teamId }

    override fun observeTeamRankings(sortKey: String): Flow<List<TeamRankingEntryEntity>> =
        version.map { teamRankingRows(sortKey) }
    override suspend fun deleteTeamRankings(sortKey: String) {
        teamRankings.keys.removeIf { it.first == sortKey }
        changed()
    }
    override suspend fun deleteTeamRankingRange(sortKey: String, from: Int, to: Int) {
        teamRankings.keys.removeIf { it.first == sortKey && it.second >= from && it.second < to }
        changed()
    }
    override suspend fun upsertTeamRankings(rows: List<TeamRankingEntryEntity>) {
        rows.forEach { teamRankings[it.sortKey to it.listIndex] = it }
        changed()
    }
    override fun observeTeam(id: Int): Flow<TeamEntity?> = version.map { teams[id] }
    override fun observeTeamMembers(teamId: Int): Flow<List<TeamMemberEntity>> = version.map { members(teamId) }
    override suspend fun upsertTeam(team: TeamEntity) { teams[team.id] = team; changed() }
    override suspend fun deleteTeamMembers(teamId: Int) { teamMembers.keys.removeIf { it.first == teamId }; changed() }
    override suspend fun upsertTeamMembers(members: List<TeamMemberEntity>) {
        members.forEach { teamMembers[it.teamId to it.playerId] = it }
        changed()
    }

    override suspend fun response(cacheKey: String) = responses[cacheKey]
    override suspend fun upsertResponse(response: ResponseCacheEntity) { responses[response.cacheKey] = response; changed() }
}
