package app.aligulite

import android.content.Context
import app.aligulite.data.settings.SettingsRepository

/** Manual dependency container: one instance per process, owned by [AliguliteApplication]. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val settings: SettingsRepository = SettingsRepository(appContext)
}
