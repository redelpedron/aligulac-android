package app.aligulacandroid.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aligulacandroid.R
import app.aligulacandroid.data.settings.ThemeMode
import app.aligulacandroid.ui.OverflowMenu
import app.aligulacandroid.ui.components.FavouriteButton
import app.aligulacandroid.ui.components.PlayerMatchRow
import app.aligulacandroid.ui.components.RaceBadge
import app.aligulacandroid.ui.components.raceName
import app.aligulacandroid.ui.model.PlayerHeaderUi
import app.aligulacandroid.ui.model.WinLossUi
import app.aligulacandroid.ui.navigation.AligulacLinks
import app.aligulacandroid.ui.components.ChartPalette
import app.aligulacandroid.ui.components.ChartSeries
import app.aligulacandroid.ui.components.LineChart
import app.aligulacandroid.ui.components.ShareButton
import app.aligulacandroid.domain.PeriodCalendar
import app.aligulacandroid.domain.RatingPoint
import java.time.LocalDate
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
    onOpenPlayer: (Int) -> Unit,
    onOpenTeam: (Int) -> Unit,
    onCompare: (tag: String) -> Unit,
) {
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
    LaunchedEffect(nearEnd, state.matches.size) {
        if (nearEnd && state.matches.isNotEmpty()) viewModel.loadMore()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.player?.tag ?: stringResource(R.string.player)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = { state.player?.let { onCompare(it.tag) } }, enabled = state.player != null) {
                        Icon(painterResource(R.drawable.ic_compare), contentDescription = stringResource(R.string.head_to_head))
                    }
                    ShareButton(
                        title = state.player?.tag,
                        url = state.player?.let { AligulacLinks.playerUrl(it.id, it.tag) },
                    )
                    FavouriteButton(
                        isFavourite = state.isFavourite,
                        enabled = state.player != null,
                        onToggle = viewModel::toggleFavourite,
                    )
                    OverflowMenu(mode = themeMode, onToggleTheme = onToggleTheme, onOpenAbout = onOpenAbout)
                },
            )
        },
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
                item(key = "header") {
                    state.player?.let { PlayerHeader(it, onOpenTeam) }
                }
                if (state.history.size >= 2) {
                    item(key = "history") {
                        RatingHistorySection(state.history, state.periodAnchor)
                    }
                }
                val pastTeams = state.player?.pastTeams.orEmpty()
                if (pastTeams.isNotEmpty()) {
                    item(key = "past-teams-title") { SectionTitle(stringResource(R.string.player_past_teams)) }
                    items(pastTeams, key = { "past-${it.teamId}-${it.start}" }) { spell ->
                        Text(
                            text = buildString {
                                append(spell.name)
                                val span = listOfNotNull(spell.start, spell.end).joinToString(" – ")
                                if (span.isNotEmpty()) append(" · $span")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenTeam(spell.teamId) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
                item(key = "matches-title") {
                    Text(
                        text = buildString {
                            append(stringResource(R.string.matches))
                            state.totalMatches?.let { append(" · " + stringResource(R.string.matches_total, it)) }
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                    )
                }
                items(state.matches, key = { it.matchId }) { match ->
                    PlayerMatchRow(match = match, onClick = { onOpenPlayer(match.opponentId) })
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
private fun PlayerHeader(player: PlayerHeaderUi, onOpenTeam: (Int) -> Unit) {
    Column(Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RaceBadge(player.race, width = 34.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = listOfNotNull(player.flag, player.tag).joinToString(" "),
                    style = MaterialTheme.typography.headlineSmall,
                )
                val subtitle = listOfNotNull(player.name, raceName(player.race)).joinToString(" · ")
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (player.teamId != null) {
                    Text(
                        text = player.teamName ?: stringResource(R.string.team),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clickable { onOpenTeam(player.teamId) }
                            .padding(vertical = 4.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (player.rating != null) {
                    Text(stringResource(R.string.rating), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(player.rating.toString(), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
                        player.position?.let {
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.player_rank, it),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                        }
                    }
                    MatchupTable(player)
                } else {
                    Text(
                        text = stringResource(if (player.hasDetail) R.string.player_no_rating else R.string.player_loading_rating),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                player.earnings?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.player_total_earnings, it), style = MaterialTheme.typography.bodyMedium)
                }
                if (player.aliases.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.player_also_known_as, player.aliases.joinToString(", ")),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

/** Rating, place and recent games against each race, then recent games overall. */
@Composable
private fun MatchupTable(player: PlayerHeaderUi) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row {
            Spacer(Modifier.width(44.dp))
            Text(stringResource(R.string.rating), style = MaterialTheme.typography.labelSmall, color = muted, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.player_rank_header), style = MaterialTheme.typography.labelSmall, color = muted, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.player_recent_games), style = MaterialTheme.typography.labelSmall, color = muted, modifier = Modifier.weight(1.3f))
        }
        player.matchups.forEach { row ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.width(44.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("v", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(2.dp))
                    RaceBadge(row.race, width = 18.dp)
                }
                Text(row.rating.toString(), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text(row.position?.let { "#$it" } ?: "–", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(row.form?.takeIf { it.games > 0 }?.let { winLoss(it) } ?: "–", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1.3f))
            }
        }
        player.form?.let { form ->
            Text(
                text = player.formSince?.let { stringResource(R.string.player_form_since, winLoss(form), it) }
                    ?: stringResource(R.string.player_form, winLoss(form)),
                style = MaterialTheme.typography.bodySmall,
                color = muted,
            )
        }
    }
}

@Composable
private fun winLoss(value: WinLossUi): String = stringResource(R.string.win_loss, value.wins, value.losses)

private enum class HistoryLine { OVERALL, VS_P, VS_T, VS_Z }

/** The rating curve across the player's career; the versus-race lines can be switched on. */
@Composable
private fun RatingHistorySection(history: List<RatingPoint>, anchor: Pair<Int, LocalDate>?) {
    var shown by remember { mutableStateOf(setOf(HistoryLine.OVERALL)) }
    val labels = mapOf(
        HistoryLine.OVERALL to stringResource(R.string.rating_overall),
        HistoryLine.VS_P to "vP",
        HistoryLine.VS_T to "vT",
        HistoryLine.VS_Z to "vZ",
    )
    val series = HistoryLine.entries.filter { it in shown }.map { line ->
        ChartSeries(
            label = labels.getValue(line),
            color = ChartPalette[line.ordinal],
            points = history.map { point ->
                point.period to when (line) {
                    HistoryLine.OVERALL -> point.rating
                    HistoryLine.VS_P -> point.vsP
                    HistoryLine.VS_T -> point.vsT
                    HistoryLine.VS_Z -> point.vsZ
                }
            },
        )
    }
    val periodLabel = stringResource(R.string.period_short)
    Column(Modifier.padding(horizontal = 16.dp)) {
        SectionTitleInline(stringResource(R.string.rating_history))
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HistoryLine.entries.forEach { line ->
                FilterChip(
                    selected = line in shown,
                    onClick = {
                        val next = if (line in shown) shown - line else shown + line
                        if (next.isNotEmpty()) shown = next
                    },
                    label = { Text(labels.getValue(line)) },
                )
            }
        }
        val peak = history.maxBy { it.rating }
        LineChart(
            series = series,
            xLabel = { period -> anchor?.let { PeriodCalendar.startOf(period, it.first, it.second).year.toString() } ?: "$periodLabel $period" },
            selectedLabel = { period -> anchor?.let { PeriodCalendar.startOf(period, it.first, it.second).toString() } ?: "$periodLabel $period" },
            description = stringResource(R.string.rating_history_description, peak.rating, history.size),
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            text = stringResource(R.string.rating_peak, peak.rating) +
                (anchor?.let { " · " + PeriodCalendar.startOf(peak.period, it.first, it.second) } ?: ""),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SectionTitleInline(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
    )
}
