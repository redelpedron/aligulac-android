package app.aligulacandroid

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import app.aligulacandroid.data.settings.AppLanguage
import app.aligulacandroid.ui.AligulacAndroidApp
import app.aligulacandroid.ui.theme.AligulacAndroidTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    // Below Android 13 the in-app language choice is applied here; above, the system does it.
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as AligulacAndroidApplication).container
        val settings = container.settings

        setContent {
            // null until DataStore answers (a few ms); the window background covers that gap.
            val mode by settings.themeMode.collectAsState(initial = null)
            val scope = rememberCoroutineScope()

            mode?.let { current ->
                // Bar icons follow the app's theme, not the system's.
                LaunchedEffect(current) {
                    val transparent = android.graphics.Color.TRANSPARENT
                    val style = if (current.isDark) {
                        SystemBarStyle.dark(transparent)
                    } else {
                        SystemBarStyle.light(transparent, transparent)
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }

                AligulacAndroidTheme(mode = current) {
                    AligulacAndroidApp(
                        container = container,
                        themeMode = current,
                        onToggleTheme = { scope.launch { settings.setThemeMode(current.next()) } },
                    )
                }
            }
        }
    }
}
