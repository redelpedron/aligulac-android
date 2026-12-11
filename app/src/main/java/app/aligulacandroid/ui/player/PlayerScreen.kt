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
                    Text(player.rating.toString(), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "vP ${player.vsP} · vT ${player.vsT} · vZ ${player.vsZ}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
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
