package app.aligulacandroid.ui.picker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aligulacandroid.R
import app.aligulacandroid.data.settings.Favourite
import app.aligulacandroid.domain.Display
import app.aligulacandroid.ui.components.RaceBadge
import app.aligulacandroid.ui.search.SearchViewModel
import app.aligulacandroid.ui.text.asString
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Result handed back from the picker through the caller's SavedStateHandle. */
@Serializable
data class PickedPlayer(val id: Int, val tag: String, val race: String, val country: String? = null) {
    fun encode(): String = Json.encodeToString(serializer(), this)

    companion object {
        /** SavedStateHandle key the picker writes to on the screen that opened it. */
        const val RESULT_KEY = "picked_player"

        fun decode(raw: String?): PickedPlayer? =
            raw?.let { runCatching { Json.decodeFromString(serializer(), it) }.getOrNull() }
    }
}

/** Search restricted to players; favourite players are offered while the box is empty. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerPickerScreen(
    title: String,
    viewModel: SearchViewModel,
    onBack: () -> Unit,
    onPick: (PickedPlayer) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val candidates: List<PickedPlayer> = if (state.query.isBlank()) {
        state.favourites
            .filter { it.kind == Favourite.Kind.PLAYER }
            .map { PickedPlayer(it.id, it.label, it.race ?: "", it.country) }
    } else {
        state.result?.players.orEmpty().map { PickedPlayer(it.id, it.tag, it.race, it.country) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text(stringResource(R.string.picker_search_players)) },
                singleLine = true,
                leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
            if (state.searching) LinearProgressIndicator(Modifier.fillMaxWidth()) else Spacer(Modifier.height(4.dp))

            val hint = when {
                state.error != null -> state.error!!.asString()
                state.query.isBlank() && candidates.isEmpty() -> stringResource(R.string.picker_hint)
                state.query.isNotBlank() && state.result != null && candidates.isEmpty() -> stringResource(R.string.picker_no_players)
                else -> null
            }
            hint?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                )
            }
            LazyColumn(Modifier.fillMaxSize()) {
                items(candidates, key = { it.id }) { player ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(player) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RaceBadge(player.race)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = listOfNotNull(Display.flag(player.country), player.tag).joinToString(" "),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}
