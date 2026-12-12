package app.aligulacandroid.ui.event

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import app.aligulacandroid.data.settings.ThemeMode
import app.aligulacandroid.ui.OverflowMenu
import app.aligulacandroid.ui.components.LoadMoreButton
import app.aligulacandroid.ui.components.ResultMatchRow
import app.aligulacandroid.ui.components.ShareButton
import app.aligulacandroid.ui.navigation.AligulacLinks
import androidx.compose.foundation.clickable
import androidx.compose.material3.TextButton
import app.aligulacandroid.ui.text.asString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventScreen(
    viewModel: EventViewModel,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
    onOpenHeadToHead: (Int, Int) -> Unit,
    onOpenEvent: (Int) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val event = state.event

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(event?.name ?: stringResource(R.string.event), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    ShareButton(title = event?.fullName, url = event?.let { AligulacLinks.eventUrl(it.id, it.fullName) })
                    OverflowMenu(mode = themeMode, onToggleTheme = onToggleTheme, onOpenAbout = onOpenAbout)
                },
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.loading && (event != null || state.matches.isNotEmpty()),
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            LazyColumn(Modifier.fillMaxSize()) {
                item(key = "header") {
                    Column(Modifier.padding(16.dp)) {
                        if (event != null) {
                            Text(event.fullName, style = MaterialTheme.typography.titleLarge)
                            val meta = listOfNotNull(event.kind, event.dates)
                            if (meta.isNotEmpty()) {
                                Text(
                                    text = meta.joinToString(" · "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        state.error?.let {
                            Text(
                                text = it.asString(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
                event?.parentId?.let { parent ->
                    item(key = "parent") {
                        TextButton(onClick = { onOpenEvent(parent) }, modifier = Modifier.padding(horizontal = 8.dp)) {
                            Text(stringResource(R.string.event_up))
                        }
                    }
                }
                if (state.children.isNotEmpty()) {
                    item(key = "children-title") {
                        Text(
                            text = stringResource(R.string.section_with_count, stringResource(R.string.event_parts), state.children.size),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
                        )
                    }
                    items(state.children, key = { "child-${it.id}" }) { child ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onOpenEvent(child.id) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text(child.name, style = MaterialTheme.typography.titleSmall)
                            child.dates?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                if (state.loading && event == null && state.matches.isEmpty()) {
                    item(key = "loading") {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) { CircularProgressIndicator() }
                    }
                }
                if (state.matches.isNotEmpty()) {
                    item(key = "matches-title") {
                        val total = state.totalMatches ?: state.matches.size
                        Text(
                            text = if (total > state.matches.size) {
                                stringResource(R.string.matches_latest_of, state.matches.size, total)
                            } else {
                                stringResource(R.string.section_with_count, stringResource(R.string.matches), total)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
                        )
                    }
                    items(state.matches, key = { it.matchId }) { match ->
                        ResultMatchRow(
                            match = match,
                            onClick = { onOpenHeadToHead(match.aId, match.bId) },
                            showEvent = true,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    if (state.nextPage != null) {
                        item(key = "more") {
                            LoadMoreButton(loading = state.loadingMore, onClick = viewModel::loadMore)
                        }
                    }
                } else if (!state.loading && state.error == null) {
                    item(key = "empty") {
                        Text(
                            text = stringResource(R.string.event_no_matches),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                        )
                    }
                }
            }
        }
    }
}
