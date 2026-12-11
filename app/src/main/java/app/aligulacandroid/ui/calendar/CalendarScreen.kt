package app.aligulacandroid.ui.calendar

import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aligulacandroid.R
import app.aligulacandroid.data.settings.ThemeMode
import app.aligulacandroid.ui.OverflowMenu
import app.aligulacandroid.ui.model.dayLabel
import app.aligulacandroid.ui.text.asString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val calendar = state.calendar
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    LaunchedEffect(viewModel) { viewModel.messages.collect { snackbar.showSnackbar(it.resolve(resources)) } }

    // Start at today once, not again after a pull-to-refresh or when coming back to the screen.
    val listState = rememberLazyListState()
    var positioned by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(calendar) {
        if (calendar != null && !positioned) {
            listState.scrollToItem(calendar.todayIndex)
            positioned = true
        }
    }

    val uriHandler = LocalUriHandler.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.calendar))
                        if (state.zoneLabel.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.calendar_times_in, state.zoneLabel),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    OverflowMenu(mode = themeMode, onToggleTheme = onToggleTheme, onOpenAbout = onOpenAbout)
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.loading && calendar != null,
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                when {
                    calendar == null && state.loading -> item(key = "loading") {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) { CircularProgressIndicator() }
                    }
                    calendar == null -> item(key = "error") { Notice(state.error?.asString() ?: stringResource(R.string.calendar_load_failed)) }
                    calendar.rows.isEmpty() -> item(key = "empty") { Notice(stringResource(R.string.calendar_empty)) }
                    else -> items(calendar.rows, key = { it.key }) { row ->
                        when (row) {
                            is CalendarRowUi.DayHeader -> DayHeaderRow(row)
                            is CalendarRowUi.Event -> EventRow(
                                event = row,
                                // No browser installed: nothing to open, and nothing worth an error.
                                onOpen = { url -> runCatching { uriHandler.openUri(url) } },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayHeaderRow(header: CalendarRowUi.DayHeader) {
    Column {
        Text(
            text = dayLabel(header.date, LocalConfiguration.current.locales[0]).let {
                if (header.isToday) stringResource(R.string.calendar_day_today, it) else it
            },
            style = MaterialTheme.typography.titleSmall,
            color = if (header.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun EventRow(event: CalendarRowUi.Event, onOpen: (String) -> Unit) {
    val url = event.url
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // Events the feed marks as over are dimmed, not hidden: they are still part of the day.
            .alpha(if (event.isOver) 0.6f else 1f)
            .clickable(enabled = url != null, onClickLabel = stringResource(R.string.calendar_open_liquipedia)) { url?.let(onOpen) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = event.time,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.width(56.dp),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (event.description.isNotEmpty()) {
                Text(
                    text = event.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = event.game,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
