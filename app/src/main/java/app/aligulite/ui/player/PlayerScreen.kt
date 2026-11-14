package app.aligulite.ui.player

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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aligulite.R
import app.aligulite.data.settings.ThemeMode
import app.aligulite.domain.Display
import app.aligulite.ui.ThemeToggleButton
import app.aligulite.ui.components.FavouriteButton
import app.aligulite.ui.components.RaceBadge
import app.aligulite.ui.model.PlayerHeaderUi
import app.aligulite.ui.model.PlayerMatchUi
import app.aligulite.ui.theme.AliguliteTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
    onOpenPlayer: (Int) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) { viewModel.messages.collect { snackbar.showSnackbar(it) } }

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
                title = { Text(state.player?.tag ?: "Player") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                    }
                },
                actions = {
                    FavouriteButton(
                        isFavourite = state.isFavourite,
                        enabled = state.player != null,
                        onToggle = viewModel::toggleFavourite,
                    )
                    ThemeToggleButton(mode = themeMode, onToggle = onToggleTheme)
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
                    state.player?.let { PlayerHeader(it) }
                }
                item(key = "matches-title") {
                    Text(
                        text = buildString {
                            append("Matches")
                            state.totalMatches?.let { append(" · $it total") }
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                    )
                }
                items(state.matches, key = { it.matchId }) { match ->
                    MatchRow(match = match, onClick = { onOpenPlayer(match.opponentId) })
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
private fun PlayerHeader(player: PlayerHeaderUi) {
    Column(Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RaceBadge(player.race, width = 34.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = listOfNotNull(player.flag, player.tag).joinToString(" "),
                    style = MaterialTheme.typography.headlineSmall,
                )
                val subtitle = listOfNotNull(player.name, Display.raceName(player.race)).joinToString(" · ")
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(16.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (player.rating != null) {
                    Text("Rating", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(player.rating.toString(), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "vP ${player.vsP} · vT ${player.vsT} · vZ ${player.vsZ}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    Text(
                        text = if (player.hasDetail) "No current rating" else "Loading rating…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                player.earnings?.let {
                    Spacer(Modifier.height(8.dp))
                    Text("Total earnings $it", style = MaterialTheme.typography.bodyMedium)
                }
                if (player.aliases.isNotEmpty()) {
                    Text(
                        text = "Also known as ${player.aliases.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchRow(match: PlayerMatchUi, onClick: () -> Unit) {
    val extras = AliguliteTheme.extras
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${match.ownScore}–${match.opponentScore}",
            style = MaterialTheme.typography.titleMedium,
            color = if (match.won) extras.win else extras.loss,
            modifier = Modifier.width(48.dp),
        )
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("vs ", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                RaceBadge(match.opponentRace, width = 16.dp)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = listOfNotNull(match.opponentFlag, match.opponentTag).joinToString(" "),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            match.event?.let {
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
            Text(match.date, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = if (match.offline) "Offline" else "Online",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
