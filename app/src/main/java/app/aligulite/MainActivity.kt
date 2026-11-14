package app.aligulite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.aligulite.data.settings.ThemeMode
import app.aligulite.ui.ThemeToggleButton
import app.aligulite.ui.theme.AliguliteTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = (application as AliguliteApplication).container.settings

        setContent {
            // null until DataStore answers (a few ms); the window background covers that gap.
            val mode by settings.themeMode.collectAsState(initial = null)
            val scope = rememberCoroutineScope()

            mode?.let { current ->
                // Bar icons follow the app's theme, not the system's.
                LaunchedEffect(current) {
                    val transparent = android.graphics.Color.TRANSPARENT
                    val style = if (current == ThemeMode.DARK) {
                        SystemBarStyle.dark(transparent)
                    } else {
                        SystemBarStyle.light(transparent, transparent)
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }

                AliguliteTheme(mode = current) {
                    HomeScreen(
                        mode = current,
                        onToggleTheme = { scope.launch { settings.setThemeMode(current.toggled()) } },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(mode: ThemeMode, onToggleTheme: () -> Unit) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = { ThemeToggleButton(mode = mode, onToggle = onToggleTheme) },
            )
        },
    ) { padding ->
        // Temporary palette check; the rankings screen replaces this in a later patch.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Aligulite ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.headlineMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = {}) { Text("Primary") }
                FilledTonalButton(onClick = {}) { Text("Tonal") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Text("+42", color = AliguliteTheme.extras.win, style = MaterialTheme.typography.titleLarge)
                Text("−17", color = AliguliteTheme.extras.loss, style = MaterialTheme.typography.titleLarge)
                Text("±0", color = AliguliteTheme.extras.neutral, style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

@Preview(name = "Dark")
@Composable
private fun HomeScreenDarkPreview() {
    AliguliteTheme(ThemeMode.DARK) { HomeScreen(ThemeMode.DARK, onToggleTheme = {}) }
}

@Preview(name = "Light")
@Composable
private fun HomeScreenLightPreview() {
    AliguliteTheme(ThemeMode.LIGHT) { HomeScreen(ThemeMode.LIGHT, onToggleTheme = {}) }
}
