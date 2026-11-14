package app.aligulite.data.db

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
    ],
    version = 1,
    // A disposable cache: schema changes use destructive migration, so no schema history is kept.
    exportSchema = false,
)
abstract class AliguliteDatabase : RoomDatabase() {
    abstract fun cacheDao(): CacheDao

    companion object {
        const val FILE_NAME = "aligulite-cache.db"
    }
}
