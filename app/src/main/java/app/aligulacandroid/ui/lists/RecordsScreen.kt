package app.aligulacandroid.ui.lists

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.aligulacandroid.R
import app.aligulacandroid.data.repository.AligulacRepository
import app.aligulacandroid.domain.HallOfFameEntry
import app.aligulacandroid.domain.PeakRecord
import app.aligulacandroid.domain.PeakRecords
import app.aligulacandroid.domain.RatingTrajectory
import app.aligulacandroid.ui.components.BackTopBar
import app.aligulacandroid.ui.components.CenteredNote
import app.aligulacandroid.ui.components.CenteredProgress
import app.aligulacandroid.ui.components.ChartPalette
import app.aligulacandroid.ui.components.ChartSeries
import app.aligulacandroid.ui.components.LineChart
import app.aligulacandroid.ui.components.ListSectionTitle
import app.aligulacandroid.ui.components.PlayerValueRow
import app.aligulacandroid.ui.components.ShareButton
import app.aligulacandroid.ui.navigation.RecordsTab
import app.aligulacandroid.ui.text.asString
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecordsUiState(
    val tab: RecordsTab,
    val hallOfFame: Loadable<List<HallOfFameEntry>> = Loadable(),
    val peaks: Loadable<PeakRecords> = Loadable(),
    val history: Loadable<List<RatingTrajectory>> = Loadable(),
)

/** Hall of Fame, peak ratings and the top rating curves; each tab loads (one request) when first shown. */
class RecordsViewModel(private val repository: AligulacRepository, initialTab: RecordsTab) : ViewModel() {
    private val mutableState = MutableStateFlow(RecordsUiState(tab = initialTab))
    val state: StateFlow<RecordsUiState> = mutableState.asStateFlow()

    init {
        load(initialTab, force = false)
    }

    fun select(tab: RecordsTab) {
        mutableState.update { it.copy(tab = tab) }
        val current = mutableState.value
        val loaded = when (tab) {
            RecordsTab.HALL_OF_FAME -> current.hallOfFame.data != null || current.hallOfFame.loading
            RecordsTab.PEAKS -> current.peaks.data != null || current.peaks.loading
            RecordsTab.HISTORY -> current.history.data != null || current.history.loading
        }
        if (!loaded) load(tab, force = false)
    }

    fun refresh() = load(mutableState.value.tab, force = true)

    private fun load(tab: RecordsTab, force: Boolean) {
        viewModelScope.launch {
            when (tab) {
                RecordsTab.HALL_OF_FAME -> {
                    mutableState.update { it.copy(hallOfFame = it.hallOfFame.copy(loading = true)) }
                    val result = mutableState.value.hallOfFame.reload { repository.hallOfFame(force) }
                    mutableState.update { it.copy(hallOfFame = result) }
                }
                RecordsTab.PEAKS -> {
                    mutableState.update { it.copy(peaks = it.peaks.copy(loading = true)) }
                    val result = mutableState.value.peaks.reload { repository.peakRecords(force) }
                    mutableState.update { it.copy(peaks = result) }
                }
                RecordsTab.HISTORY -> {
                    mutableState.update { it.copy(history = it.history.copy(loading = true)) }
                    val result = mutableState.value.history.reload { repository.ratingTrajectories(force) }
                    mutableState.update { it.copy(history = result) }
                }
            }
        }
    }
}

@Composable
fun RecordsScreen(viewModel: RecordsViewModel, onBack: () -> Unit, onOpenPlayer: (Int) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val loading = when (state.tab) {
        RecordsTab.HALL_OF_FAME -> state.hallOfFame.loading
        RecordsTab.PEAKS -> state.peaks.loading
        RecordsTab.HISTORY -> state.history.loading
    }
    val sitePath = when (state.tab) {
        RecordsTab.HALL_OF_FAME -> "hof"
        RecordsTab.PEAKS -> "race"
        RecordsTab.HISTORY -> "history"
    }
    Scaffold(
        topBar = {
            BackTopBar(stringResource(R.string.records), onBack) {
                ShareButton(stringResource(R.string.records), "https://aligulac.com/records/$sitePath/")
            }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            PrimaryTabRow(selectedTabIndex = state.tab.ordinal) {
                RecordsTab.entries.forEach { tab ->
                    Tab(
                        selected = state.tab == tab,
                        onClick = { viewModel.select(tab) },
                        text = {
                            Text(
                                stringResource(
                                    when (tab) {
                                        RecordsTab.HALL_OF_FAME -> R.string.records_hall_of_fame
                                        RecordsTab.PEAKS -> R.string.records_peaks
                                        RecordsTab.HISTORY -> R.string.records_history
                                    },
                                ),
                            )
                        },
                    )
                }
            }
            PullToRefreshBox(isRefreshing = loading, onRefresh = viewModel::refresh, modifier = Modifier.fillMaxSize()) {
                LazyColumn(Modifier.fillMaxSize()) {
                    when (state.tab) {
                        RecordsTab.HALL_OF_FAME -> hallOfFame(state.hallOfFame, onOpenPlayer)
                        RecordsTab.PEAKS -> peaks(state.peaks, onOpenPlayer)
                        RecordsTab.HISTORY -> history(state.history, onOpenPlayer)
                    }
                }
            }
        }
    }
}

private fun <T> LazyListScope.status(state: Loadable<T>) {
    state.error?.let { item(key = "error") { CenteredNote(it.asString(), isError = true) } }
    if (state.loading && state.data == null) item(key = "loading") { CenteredProgress() }
}

private fun LazyListScope.hallOfFame(state: Loadable<List<HallOfFameEntry>>, onOpenPlayer: (Int) -> Unit) {
    item(key = "hof-intro") { Intro(stringResource(R.string.records_hall_of_fame_intro)) }
    status(state)
    items(state.data.orEmpty(), key = { "hof-${it.rank}-${it.player.id}" }) { entry ->
        PlayerValueRow(
            rank = entry.rank,
            player = entry.player,
            detail = listOfNotNull(entry.from, entry.to).joinToString(" – ").ifEmpty { null },
            value = String.format(Locale.US, "%.1f", entry.domination),
            onClick = { onOpenPlayer(entry.player.id) },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

private fun LazyListScope.peaks(state: Loadable<PeakRecords>, onOpenPlayer: (Int) -> Unit) {
    item(key = "peaks-intro") { Intro(stringResource(R.string.records_peaks_intro)) }
    status(state)
    val records = state.data ?: return
    peakSection("overall", records.overall, onOpenPlayer) { stringResource(R.string.rating_overall) }
    peakSection("vp", records.vsP, onOpenPlayer) { stringResource(R.string.matchup_vs, stringResource(R.string.race_protoss)) }
    peakSection("vt", records.vsT, onOpenPlayer) { stringResource(R.string.matchup_vs, stringResource(R.string.race_terran)) }
    peakSection("vz", records.vsZ, onOpenPlayer) { stringResource(R.string.matchup_vs, stringResource(R.string.race_zerg)) }
}

private fun LazyListScope.peakSection(
    key: String,
    records: List<PeakRecord>,
    onOpenPlayer: (Int) -> Unit,
    title: @Composable () -> String,
) {
    if (records.isEmpty()) return
    item(key = "peak-title-$key") { ListSectionTitle(title()) }
    items(records.withIndex().toList(), key = { "peak-$key-${it.index}" }) { (i, record) ->
        PlayerValueRow(
            rank = i + 1,
            player = record.player,
            detail = record.date,
            value = record.rating.toString(),
            onClick = { onOpenPlayer(record.player.id) },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

private fun LazyListScope.history(state: Loadable<List<RatingTrajectory>>, onOpenPlayer: (Int) -> Unit) {
    item(key = "history-intro") { Intro(stringResource(R.string.records_history_intro)) }
    status(state)
    val trajectories = state.data.orEmpty().take(ChartPalette.size)
    if (trajectories.isEmpty()) return
    item(key = "history-chart") { TrajectoryChart(trajectories) }
    items(trajectories, key = { "history-${it.player.id}" }) { trajectory ->
        PlayerValueRow(
            rank = null,
            player = trajectory.player,
            detail = null,
            value = trajectory.peak.toString(),
            onClick = { onOpenPlayer(trajectory.player.id) },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** The top players' rating curves on one chart; players can be switched off to compare a few. */
@Composable
private fun TrajectoryChart(trajectories: List<RatingTrajectory>) {
    var hidden by remember(trajectories) { mutableStateOf(emptySet<Int>()) }
    val dates = remember(trajectories) {
        trajectories.flatMap { it.points }.mapNotNull { p -> p.date?.let { p.period to it } }.toMap()
    }
    val series = trajectories.mapIndexedNotNull { i, t ->
        if (t.player.id in hidden) null else ChartSeries(t.player.tag, ChartPalette[i], t.points.map { it.period to it.rating })
    }
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            trajectories.forEach { t ->
                FilterChip(
                    selected = t.player.id !in hidden,
                    onClick = {
                        val next = if (t.player.id in hidden) hidden - t.player.id else hidden + t.player.id
                        if (next.size < trajectories.size) hidden = next
                    },
                    label = { Text(t.player.tag) },
                )
            }
        }
        if (series.isNotEmpty()) {
            val periodLabel = stringResource(R.string.period_short)
            LineChart(
                series = series,
                xLabel = { period -> nearestDate(dates, period)?.take(4) ?: "$periodLabel $period" },
                selectedLabel = { period -> nearestDate(dates, period) ?: "$periodLabel $period" },
                description = stringResource(R.string.records_history),
                height = 260.dp,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
    }
}

private fun nearestDate(dates: Map<Int, String>, period: Int): String? =
    dates[period] ?: dates.minByOrNull { kotlin.math.abs(it.key - period) }?.value

@Composable
private fun Intro(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(16.dp),
    )
}
