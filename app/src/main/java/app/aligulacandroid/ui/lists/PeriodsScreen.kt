package app.aligulacandroid.ui.lists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.aligulacandroid.R
import app.aligulacandroid.data.repository.AligulacRepository
import app.aligulacandroid.domain.Period
import app.aligulacandroid.domain.RemoteDataException
import app.aligulacandroid.ui.components.BackTopBar
import app.aligulacandroid.ui.components.CenteredNote
import app.aligulacandroid.ui.components.CenteredProgress
import app.aligulacandroid.ui.components.LoadMoreButton
import app.aligulacandroid.ui.components.RaceBadge
import app.aligulacandroid.ui.model.userMessage
import app.aligulacandroid.ui.text.UiText
import app.aligulacandroid.ui.text.asString
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PeriodsUiState(
    val periods: List<Period> = emptyList(),
    val nextOffset: Int? = null,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: UiText? = null,
)

/** The inventory of rating periods, newest first, 50 at a time. */
class PeriodsViewModel(private val repository: AligulacRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(PeriodsUiState())
    val state: StateFlow<PeriodsUiState> = mutableState.asStateFlow()

    init {
        load(force = false)
    }

    fun refresh() = load(force = true)

    private fun load(force: Boolean) {
        viewModelScope.launch {
            mutableState.update { it.copy(loading = true) }
            try {
                val page = repository.periods(offset = 0, force = force)
                mutableState.value = PeriodsUiState(periods = page.periods, nextOffset = page.nextOffset, loading = false)
            } catch (e: RemoteDataException) {
                mutableState.update { it.copy(loading = false, error = e.userMessage()) }
            }
        }
    }

    fun loadMore() {
        val current = mutableState.value
        val offset = current.nextOffset ?: return
        if (current.loadingMore || current.loading) return
        viewModelScope.launch {
            mutableState.update { it.copy(loadingMore = true) }
            try {
                val page = repository.periods(offset = offset)
                mutableState.update {
                    // A new period shifts every later page by one; drop the repeat.
                    it.copy(periods = (it.periods + page.periods).distinctBy { p -> p.id }, nextOffset = page.nextOffset, loadingMore = false)
                }
            } catch (e: RemoteDataException) {
                mutableState.update { it.copy(loadingMore = false, error = e.userMessage()) }
            }
        }
    }
}

@Composable
fun PeriodsScreen(viewModel: PeriodsViewModel, onBack: () -> Unit, onPick: (Period) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(topBar = { BackTopBar(stringResource(R.string.periods), onBack) }) { padding ->
        PullToRefreshBox(
            isRefreshing = state.loading && state.periods.isNotEmpty(),
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            LazyColumn(Modifier.fillMaxSize()) {
                item(key = "intro") {
                    Text(
                        text = stringResource(R.string.periods_intro),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                state.error?.let { item(key = "error") { CenteredNote(it.asString(), isError = true) } }
                if (state.loading && state.periods.isEmpty()) item(key = "loading") { CenteredProgress() }
                items(state.periods, key = { it.id }) { period ->
                    PeriodRow(period, onClick = { onPick(period) })
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                if (state.nextOffset != null && state.periods.isNotEmpty()) {
                    item(key = "more") { LoadMoreButton(loading = state.loadingMore, onClick = viewModel::loadMore) }
                }
            }
        }
    }
}

@Composable
private fun PeriodRow(period: Period, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(
            text = stringResource(R.string.period_number, period.id) + "  ·  " +
                listOfNotNull(period.startDate, period.endDate).joinToString(" – "),
            style = MaterialTheme.typography.titleSmall,
        )
        val counts = buildList {
            period.numGames?.let { add(pluralStringResource(R.plurals.game_count, it, it)) }
            period.newPlayers?.let { add(stringResource(R.string.period_new_players, it)) }
            period.returningPlayers?.let { add(stringResource(R.string.period_returning_players, it)) }
        }
        if (counts.isNotEmpty()) {
            Text(counts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val dominance = listOf("P" to period.dominanceP, "T" to period.dominanceT, "Z" to period.dominanceZ)
        if (dominance.any { it.second != null }) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    stringResource(R.string.period_race_strength),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                dominance.forEach { (race, value) ->
                    if (value != null) {
                        Spacer(Modifier.width(10.dp))
                        RaceBadge(race, width = 14.dp)
                        Spacer(Modifier.width(4.dp))
                        Text(String.format(Locale.US, "%.2f", value), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
