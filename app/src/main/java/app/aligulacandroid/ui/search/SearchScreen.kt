package app.aligulacandroid.ui.search

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aligulacandroid.R
import app.aligulacandroid.data.settings.Favourite
import app.aligulacandroid.data.settings.ThemeMode
import app.aligulacandroid.domain.Display
import app.aligulacandroid.ui.CalendarButton
import app.aligulacandroid.ui.OverflowMenu
import app.aligulacandroid.ui.components.RaceBadge
import app.aligulacandroid.ui.text.UiText
import app.aligulacandroid.ui.text.asString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onOpenPlayer: (Int) -> Unit,
    onOpenTeam: (Int) -> Unit,
    onOpenEvent: (Int) -> Unit,
    onOpenAbout: () -> Unit,
    onOpenCalendar: () -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tab_search)) },
                actions = {
                    CalendarButton(onClick = onOpenCalendar)
                    OverflowMenu(mode = themeMode, onToggleTheme = onToggleTheme, onOpenAbout = onOpenAbout)
                },
            )
        },
        bottomBar = bottomBar,
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                singleLine = true,
                leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                trailingIcon = if (state.query.isNotEmpty()) {
                    {
                        IconButton(onClick = { viewModel.onQueryChange("") }) {
                            Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.clear))
                        }
                    }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
            if (state.searching) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else {
                Spacer(Modifier.height(4.dp))
            }

            LazyColumn(Modifier.fillMaxSize()) {
                val result = state.result
                when {
                    state.query.isBlank() -> favouritesSection(state.favourites, onOpenPlayer, onOpenTeam)
                    state.error != null -> message(state.error!!)
                    result != null && result.players.isEmpty() && result.teams.isEmpty() && result.events.isEmpty() ->
                        message(UiText.of(R.string.search_nothing_found, state.query.trim()))
                    result != null -> {
                        if (result.players.isNotEmpty()) {
                            sectionTitle(R.string.tab_players)
                            items(result.players, key = { "p-${it.id}" }) { p ->
                                EntryRow(
                                    race = p.race,
                                    title = listOfNotNull(Display.flag(p.country), p.tag).joinToString(" "),
                                    subtitle = listOfNotNull(
                                        p.name?.takeIf { it.isNotBlank() },
                                        p.teams.firstOrNull()?.let { it.shortname ?: it.name },
                                    ).joinToString(" · ").ifEmpty { null },
                                    onClick = { onOpenPlayer(p.id) },
                                )
                            }
                        }
                        if (result.teams.isNotEmpty()) {
                            sectionTitle(R.string.tab_teams)
                            items(result.teams, key = { "t-${it.id}" }) { t ->
                                EntryRow(
                                    race = null,
                                    title = t.name.ifBlank { t.shortname ?: stringResource(R.string.team_with_id, t.id) },
                                    subtitle = t.shortname?.takeIf { it != t.name },
                                    onClick = { onOpenTeam(t.id) },
                                )
                            }
                        }
                        if (result.events.isNotEmpty()) {
                            sectionTitle(R.string.search_events)
                            items(result.events, key = { "e-${it.id}" }) { e ->
                                EntryRow(
                                    race = null,
                                    title = e.fullname,
                                    subtitle = null,
                                    onClick = { onOpenEvent(e.id) },
                                    icon = R.drawable.ic_results,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.favouritesSection(
    favourites: List<Favourite>,
    onOpenPlayer: (Int) -> Unit,
    onOpenTeam: (Int) -> Unit,
) {
    if (favourites.isEmpty()) {
        message(UiText.of(R.string.search_hint))
        return
    }
    sectionTitle(R.string.favourites)
    items(favourites, key = { "f-${it.kind}-${it.id}" }) { f ->
        EntryRow(
            race = f.race,
            title = listOfNotNull(Display.flag(f.country), f.label).joinToString(" "),
            subtitle = if (f.kind == Favourite.Kind.TEAM) stringResource(R.string.team) else null,
            onClick = { if (f.kind == Favourite.Kind.PLAYER) onOpenPlayer(f.id) else onOpenTeam(f.id) },
        )
    }
}

private fun LazyListScope.sectionTitle(@StringRes title: Int) {
    item(key = "title-$title") {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        )
    }
}

private fun LazyListScope.message(text: UiText) {
    item(key = "message") {
        Text(
            text = text.asString(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
        )
    }
}

/** One result row. Teams and events pass a null [race] and show [icon] in the badge's place. */
@Composable
private fun EntryRow(
    race: String?,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    @DrawableRes icon: Int = R.drawable.ic_teams,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (race != null) {
            RaceBadge(race)
        } else {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}
