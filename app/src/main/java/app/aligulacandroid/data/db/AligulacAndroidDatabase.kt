package app.aligulacandroid.data.db

import androidx.room3.Database
import androidx.room3.RoomDatabase

@Database(
    entities = [
        CacheEntryEntity::class,
        PeriodEntity::class,
        PlayerEntity::class,
        RankingEntryEntity::class,
        MatchEntity::class,
        ResponseCacheEntity::class,
        TeamRankingEntryEntity::class,
        TeamEntity::class,
        TeamMemberEntity::class,
    ],
    // 2: team tables. 3: team roster size. 4: player's current team. 5: positions, form and past teams. Bumping the version wipes the cache (destructive migration).
    version = 5,
    // A disposable cache: schema changes use destructive migration, so no schema history is kept.
    exportSchema = false,
)
abstract class AligulacAndroidDatabase : RoomDatabase() {
    abstract fun cacheDao(): CacheDao

    companion object {
        const val FILE_NAME = "aligulac-android-cache.db"
    }
}
