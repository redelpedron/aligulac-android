package app.aligulacandroid.ui.results

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aligulacandroid.R
import app.aligulacandroid.data.settings.ThemeMode
import app.aligulacandroid.ui.CalendarButton
import app.aligulacandroid.ui.OverflowMenu
import app.aligulacandroid.ui.components.ResultMatchRow
import app.aligulacandroid.ui.model.dayLabel
import app.aligulacandroid.ui.text.asString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsScreen(
    viewModel: ResultsViewModel,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onOpenEvent: (Int) -> Unit,
    onOpenHeadToHead: (Int, Int) -> Unit,
    onOpenAbout: () -> Unit,
    onOpenCalendar: () -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val results = state.results

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tab_results)) },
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
            DayBar(
                label = dayLabel(state.date, LocalConfiguration.current.locales[0]),
                matchCount = results?.matchCount,
                canGoForward = state.canGoForward,
                onPrevious = viewModel::previous,
                onNext = viewModel::next,
                onToday = viewModel::today,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            PullToRefreshBox(
                isRefreshing = state.loading && results != null,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyColumn(Modifier.fillMaxSize()) {
                    when {
                        results == null && state.loading -> item(key = "loading") {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center,
                            ) { CircularProgressIndicator() }
                        }
                        results == null -> item(key = "error") { Notice(state.error?.asString() ?: stringResource(R.string.results_load_failed)) }
                        results.groups.isEmpty() -> item(key = "empty") { Notice(stringResource(R.string.results_empty_day)) }
                        else -> results.groups.forEach { group ->
                            item(key = "event-${group.eventId}") {
                                Text(
                                    text = group.eventName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenEvent(group.eventId) }
                                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                                )
                            }
                            items(group.matches, key = { it.matchId }) { match ->
                                ResultMatchRow(match = match, onClick = { onOpenHeadToHead(match.aId, match.bId) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayBar(
    label: String,
    matchCount: Int?,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrevious) {
            Icon(painterResource(R.drawable.ic_chevron_left), contentDescription = stringResource(R.string.results_previous_day))
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            matchCount?.let {
                Text(
                    text = pluralStringResource(R.plurals.match_count, it, it),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (canGoForward) {
            TextButton(onClick = onToday) { Text(stringResource(R.string.today)) }
        }
        IconButton(onClick = onNext, enabled = canGoForward) {
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = stringResource(R.string.results_next_day))
        }
    }
}

@Composable
private fun Notice(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
    )
}
