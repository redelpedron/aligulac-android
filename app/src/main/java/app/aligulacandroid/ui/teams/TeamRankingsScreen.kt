package app.aligulacandroid.ui.teams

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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aligulacandroid.R
import app.aligulacandroid.data.api.TeamSort
import app.aligulacandroid.data.settings.ThemeMode
import app.aligulacandroid.ui.ThemeToggleButton
import app.aligulacandroid.ui.model.TeamRowUi

private fun TeamSort.label() = when (this) {
    TeamSort.ALL_KILL -> "All-kill"
    TeamSort.PROLEAGUE -> "Proleague"
    TeamSort.RATING -> "Rating"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamRankingsScreen(
    viewModel: TeamRankingsViewModel,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onOpenTeam: (Int) -> Unit,
    onOpenAbout: () -> Unit,
    bottomBar: @Composable () -> Unit,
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
    LaunchedEffect(nearEnd, state.storedCount) {
        if (nearEnd && state.storedCount > 0) viewModel.loadMore()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Teams") },
                actions = {
                    IconButton(onClick = onOpenAbout) {
                        Icon(painterResource(R.drawable.ic_info), contentDescription = "About and licences")
                    }
                    ThemeToggleButton(mode = themeMode, onToggle = onToggleTheme)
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
                item(key = "sort") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TeamSort.entries.forEach { sort ->
                            FilterChip(
                                selected = state.sort == sort,
                                onClick = { viewModel.selectSort(sort) },
                                label = { Text(sort.label()) },
                            )
                        }
                    }
                }
                if (state.rows.isEmpty() && !state.refreshing) {
                    item(key = "empty") {
                        Text(
                            text = "No teams yet. Pull down to load.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                        )
                    }
                }
                items(state.rows, key = { it.teamId }) { row ->
                    TeamRow(row = row, sort = state.sort, onClick = { onOpenTeam(row.teamId) })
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
private fun TeamRow(row: TeamRowUi, sort: TeamSort, onClick: () -> Unit) {
    val rating = row.rating?.toString() ?: "—"
    // The selected metric is the big number; the other two sit underneath.
    val (primary, secondary) = when (sort) {
        TeamSort.ALL_KILL -> (row.allKill ?: "—") to "PL ${row.proleague ?: "—"} · Rating $rating"
        TeamSort.PROLEAGUE -> (row.proleague ?: "—") to "AK ${row.allKill ?: "—"} · Rating $rating"
        TeamSort.RATING -> rating to "AK ${row.allKill ?: "—"} · PL ${row.proleague ?: "—"}"
    }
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
        Column(Modifier.weight(1f)) {
            Text(row.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val note = listOfNotNull(
                row.shortName,
                row.playerCount?.let { if (it == 1) "1 player" else "$it players" },
                if (row.smallRoster) "fewer than 5 rated" else null,
            )
            if (note.isNotEmpty()) {
                Text(
                    text = note.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(primary, style = MaterialTheme.typography.titleMedium)
            Text(secondary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
