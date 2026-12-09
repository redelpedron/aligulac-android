package app.aligulacandroid

import android.content.Context
import android.os.Build
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import app.aligulacandroid.data.api.AligulacApi
import app.aligulacandroid.data.api.OkHttpTransport
import app.aligulacandroid.data.calendar.CalendarRepository
import app.aligulacandroid.data.calendar.TlCalendarSource
import app.aligulacandroid.data.db.AligulacAndroidDatabase
import app.aligulacandroid.data.repository.AligulacRepository
import app.aligulacandroid.data.settings.FavouritesRepository
import app.aligulacandroid.data.settings.SettingsRepository
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient

/** Manual dependency container: one instance per process, owned by [AligulacAndroidApplication]. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    /** Outlives screens, so a fetch started by one screen still lands in the cache. */
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settings: SettingsRepository = SettingsRepository(appContext)

    val favourites: FavouritesRepository = FavouritesRepository(appContext)

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val userAgent = "AligulacAndroid/${BuildConfig.VERSION_NAME} (Android ${Build.VERSION.RELEASE})"

    val api: AligulacApi = AligulacApi(
        transport = OkHttpTransport(httpClient),
        baseUrl = BuildConfig.ALIGULAC_API_BASE,
        token = BuildConfig.ALIGULAC_TOKEN.ifBlank { null },
        userAgent = userAgent,
    )

    private val database: AligulacAndroidDatabase =
        Room.databaseBuilder<AligulacAndroidDatabase>(appContext, AligulacAndroidDatabase.FILE_NAME)
            .setDriver(AndroidSQLiteDriver())
            // Cache only: on a schema change, drop it and refetch rather than migrate.
            .fallbackToDestructiveMigration(true)
            .build()

    val repository: AligulacRepository = AligulacRepository(
        source = api,
        dao = database.cacheDao(),
        scope = appScope,
    )

    val calendar: CalendarRepository = CalendarRepository(
        source = TlCalendarSource(OkHttpTransport(httpClient), userAgent),
        dao = database.cacheDao(),
    )
}
