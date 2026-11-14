package app.aligulite

import android.content.Context
import android.os.Build
import app.aligulite.data.api.AligulacApi
import app.aligulite.data.api.OkHttpTransport
import app.aligulite.data.settings.SettingsRepository
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

/** Manual dependency container: one instance per process, owned by [AliguliteApplication]. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val settings: SettingsRepository = SettingsRepository(appContext)

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    val api: AligulacApi = AligulacApi(
        transport = OkHttpTransport(httpClient),
        baseUrl = BuildConfig.ALIGULAC_API_BASE,
        token = BuildConfig.ALIGULAC_TOKEN.ifBlank { null },
        userAgent = "Aligulite/${BuildConfig.VERSION_NAME} (Android ${Build.VERSION.RELEASE})",
    )
}
