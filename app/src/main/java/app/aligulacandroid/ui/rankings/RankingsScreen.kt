package app.aligulacandroid.ui.rankings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aligulacandroid.R
import app.aligulacandroid.data.settings.ThemeMode
import app.aligulacandroid.ui.CalendarButton
import app.aligulacandroid.ui.OverflowMenu
import app.aligulacandroid.ui.components.RaceBadge
import app.aligulacandroid.ui.components.RatingDiffText
import app.aligulacandroid.ui.components.raceName
import app.aligulacandroid.ui.model.RankingRowUi
import app.aligulacandroid.ui.components.CountryPickerDialog
import app.aligulacandroid.ui.components.ShareButton
import app.aligulacandroid.ui.components.countryName
import app.aligulacandroid.ui.navigation.AligulacLinks
import app.aligulacandroid.domain.Display
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

private val RACE_FILTERS = listOf<String?>(null, "P", "T", "Z", "R")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RankingsScreen(
    viewModel: RankingsViewModel,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onOpenPlayer: (Int) -> Unit,
    onOpenAbout: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenPeriods: () -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    var choosingCountry by remember { mutableStateOf(false) }
    if (choosingCountry) {
        CountryPickerDialog(
            onPick = {
                choosingCountry = false
                viewModel.selectCountry(it)
            },
            onDismiss = { choosingCountry = false },
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    LaunchedEffect(viewModel) { viewModel.messages.collect { snackbar.showSnackbar(it.resolve(resources)) } }

    val listState = rememberLazyListState()
    val nearEnd by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            last >= info.totalItemsCount - 8
        }
    }
    LaunchedEffect(nearEnd, state.rows.size) {
        if (nearEnd && state.rows.isNotEmpty()) viewModel.loadMore()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column(Modifier.clickable(onClick = onOpenPeriods)) {
                        Text(stringResource(R.string.tab_players))
                        state.period?.let {
                            Text(
                                text = if (it.startDate != null) {
                                    stringResource(R.string.rankings_period, it.id, it.startDate, it.endDate.orEmpty())
                                } else {
                                    stringResource(R.string.period_number, it.id)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    ShareButton(
                        title = stringResource(R.string.tab_players),
                        url = state.period?.takeIf { state.isPastPeriod }?.let { AligulacLinks.periodUrl(it.id) }
                            ?: "https://aligulac.com/periods/latest/",
                    )
                    CalendarButton(onClick = onOpenCalendar)
                    OverflowMenu(mode = themeMode, onToggleTheme = onToggleTheme, onOpenAbout = onOpenAbout)
                },
            )
        },
        bottomBar = bottomBar,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                item(key = "filters") {
                    RaceFilterRow(selected = state.race, onSelect = viewModel::selectRace)
                    MoreFiltersRow(
                        matchup = state.matchup,
                        country = state.country,
                        pastPeriod = state.period?.id?.takeIf { state.isPastPeriod },
                        onSelectMatchup = viewModel::selectMatchup,
                        onChooseCountry = { choosingCountry = true },
                        onClearCountry = { viewModel.selectCountry(null) },
                        onChoosePeriod = onOpenPeriods,
                        onClearPeriod = { viewModel.selectPeriod(null) },
                    )
                }
                if (state.rows.isEmpty() && !state.refreshing) {
                    item(key = "empty") {
                        Text(
                            text = stringResource(R.string.rankings_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                items(state.rows, key = { "${it.rank}-${it.playerId}" }) { row ->
                    RankingRow(row = row, matchup = state.matchup, onClick = { onOpenPlayer(row.playerId) })
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                if (state.loadingMore) {
                    item(key = "more") {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center,
                        ) { CircularProgressIndicator() }
                    }
                }
            }
        }
    }
}

@Composable
private fun RaceFilterRow(selected: String?, onSelect: (String?) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RACE_FILTERS.forEach { race ->
            FilterChip(
                selected = selected == race,
                onClick = { onSelect(race) },
                label = { Text(if (race != null) raceName(race) else stringResource(R.string.race_all)) },
                // if/else (not ?.let) so the lambda picks up the @Composable parameter type.
                leadingIcon = if (race != null) {
                    { RaceBadge(race, width = 14.dp) }
                } else {
                    null
                },
            )
        }
    }
}

private val MATCHUPS = listOf<String?>(null, "vp", "vt", "vz")

/** Matchup chips, then country and period, each a chip that clears with a second tap. */
@Composable
private fun MoreFiltersRow(
    matchup: String?,
    country: String?,
    pastPeriod: Int?,
    onSelectMatchup: (String?) -> Unit,
    onChooseCountry: () -> Unit,
    onClearCountry: () -> Unit,
    onChoosePeriod: () -> Unit,
    onClearPeriod: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MATCHUPS.forEach { value ->
            FilterChip(
                selected = matchup == value,
                onClick = { onSelectMatchup(value) },
                label = { Text(matchupLabel(value)) },
            )
        }
        FilterChip(
            selected = country != null,
            onClick = { if (country != null) onClearCountry() else onChooseCountry() },
            label = {
                Text(country?.let { listOfNotNull(Display.flag(it), countryName(it)).joinToString(" ") } ?: stringResource(R.string.country))
            },
        )
        FilterChip(
            selected = pastPeriod != null,
            onClick = { if (pastPeriod != null) onClearPeriod() else onChoosePeriod() },
            label = { Text(pastPeriod?.let { stringResource(R.string.period_number, it) } ?: stringResource(R.string.period_pick)) },
        )
    }
}

@Composable
private fun matchupLabel(value: String?): String = when (value) {
    "vp" -> stringResource(R.string.matchup_vs, stringResource(R.string.race_protoss))
    "vt" -> stringResource(R.string.matchup_vs, stringResource(R.string.race_terran))
    "vz" -> stringResource(R.string.matchup_vs, stringResource(R.string.race_zerg))
    else -> stringResource(R.string.rating_overall)
}

@Composable
private fun RankingRow(row: RankingRowUi, matchup: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = row.rank.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(36.dp),
        )
        Spacer(Modifier.width(12.dp))
        RaceBadge(row.race)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = listOfNotNull(row.flag, row.tag).joinToString(" "),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            row.team?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                row.diff?.let {
                    RatingDiffText(it)
                    Spacer(Modifier.width(6.dp))
                }
                // On a matchup list the number that decides the order is the versus-race rating.
                val main = when (matchup) {
                    "vp" -> row.vsP
                    "vt" -> row.vsT
                    "vz" -> row.vsZ
                    else -> row.rating
                }
                Text(main.toString(), style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = "vP ${row.vsP} · vT ${row.vsT} · vZ ${row.vsZ}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
