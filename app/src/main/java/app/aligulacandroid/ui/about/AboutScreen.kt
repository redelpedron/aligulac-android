package app.aligulacandroid.ui.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import app.aligulacandroid.BuildConfig
import app.aligulacandroid.R

private val CREDITS = listOf(
    "Data" to "Ratings, players, matches and predictions come from Aligulac (aligulac.com) " +
        "through the Aligulac NG API. Aligulac is free software released into the public domain " +
        "under the Unlicense (github.com/stego-research/aligulac).",
    "Calendar" to "Upcoming events come from the TL.net event calendar (tl.net/calendar), shown in " +
        "your time zone, and link to the event's Liquipedia page. Aligulac Android is not " +
        "affiliated with or endorsed by TL.net or Liquipedia.",
    "Race icons" to "The Protoss, Terran, Zerg and Random badges are Aligulac's own icons, " +
        "distributed in the Aligulac repository under the Unlicense.",
    "Trademarks" to "StarCraft and its race names and insignia are trademarks of Blizzard " +
        "Entertainment. Aligulac Android is not affiliated with or endorsed by Blizzard Entertainment " +
        "or Aligulac.",
    "Libraries" to "AndroidX and Jetpack Compose, Kotlin, kotlinx.coroutines and " +
        "kotlinx.serialization, OkHttp and Okio: Apache License 2.0. The back, search, clear, " +
        "star, compare, chevron, calendar and trend icon paths are from Google's Material icons, Apache License 2.0.",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("About") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Aligulac Android ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.headlineSmall)
            CREDITS.forEach { (title, body) ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(body, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
