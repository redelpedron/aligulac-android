package app.aligulacandroid.ui.lists

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.aligulacandroid.R
import app.aligulacandroid.data.repository.AligulacRepository
import app.aligulacandroid.domain.Display
import app.aligulacandroid.domain.EarningsEntry
import app.aligulacandroid.domain.RemoteDataException
import app.aligulacandroid.ui.components.BackTopBar
import app.aligulacandroid.ui.components.CenteredNote
import app.aligulacandroid.ui.components.CenteredProgress
import app.aligulacandroid.ui.components.LoadMoreButton
import app.aligulacandroid.ui.components.PlayerValueRow
import app.aligulacandroid.ui.components.ShareButton
import app.aligulacandroid.ui.model.userMessage
import app.aligulacandroid.ui.text.UiText
import app.aligulacandroid.ui.text.asString
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EarningsUiState(
    /** null for all time. */
    val year: Int? = null,
    val entries: List<EarningsEntry> = emptyList(),
    val totalUsd: Long? = null,
    val nextOffset: Int? = null,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: UiText? = null,
)

/** Prize money ranking, all time or for one year, 50 players at a time. */
class EarningsViewModel(private val repository: AligulacRepository, initialYear: Int?) : ViewModel() {
    private val mutableState = MutableStateFlow(EarningsUiState(year = initialYear))
    val state: StateFlow<EarningsUiState> = mutableState.asStateFlow()
    private var loadJob: Job? = null

    init {
        load(force = false)
    }

    fun selectYear(year: Int?) {
        if (year == mutableState.value.year) return
        mutableState.value = EarningsUiState(year = year)
        load(force = false)
    }

    fun refresh() = load(force = true)

    private fun load(force: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val year = mutableState.value.year
            mutableState.update { it.copy(loading = true) }
            try {
                val page = repository.earnings(year, offset = 0, force = force)
                mutableState.value = EarningsUiState(
                    year = year,
                    entries = page.entries,
                    totalUsd = page.totalUsd,
                    nextOffset = page.nextOffset,
                    loading = false,
                )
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
                val page = repository.earnings(current.year, offset = offset)
                mutableState.update {
                    if (it.year != current.year) return@update it
                    it.copy(entries = (it.entries + page.entries).distinctBy { e -> e.player.id }, nextOffset = page.nextOffset, loadingMore = false)
                }
            } catch (e: RemoteDataException) {
                mutableState.update { it.copy(loadingMore = false, error = e.userMessage()) }
            }
        }
    }

    companion object {
        /** Aligulac's earnings start with StarCraft II's first tournaments. */
        const val FIRST_YEAR = 2010
    }
}

@Composable
fun EarningsScreen(viewModel: EarningsViewModel, currentYear: Int, onBack: () -> Unit, onOpenPlayer: (Int) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            BackTopBar(stringResource(R.string.earnings), onBack) {
                ShareButton(
                    title = stringResource(R.string.earnings),
                    url = "https://aligulac.com/earnings/" + (state.year?.let { "?year=$it" } ?: ""),
                )
            }
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.loading && state.entries.isNotEmpty(),
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            LazyColumn(Modifier.fillMaxSize()) {
                item(key = "years") {
                    val years = listOf<Int?>(null) + (currentYear downTo EarningsViewModel.FIRST_YEAR)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        years.forEach { year ->
                            FilterChip(
                                selected = state.year == year,
                                onClick = { viewModel.selectYear(year) },
                                label = { Text(year?.toString() ?: stringResource(R.string.all_time)) },
                            )
                        }
                    }
                    state.totalUsd?.takeIf { it > 0 }?.let {
                        Text(
                            text = stringResource(R.string.earnings_total, Display.usd(it)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
                state.error?.let { item(key = "error") { CenteredNote(it.asString(), isError = true) } }
                if (state.loading && state.entries.isEmpty()) item(key = "loading") { CenteredProgress() }
                if (!state.loading && state.error == null && state.entries.isEmpty()) {
                    item(key = "empty") { CenteredNote(stringResource(R.string.earnings_empty)) }
                }
                items(state.entries, key = { "${it.rank}-${it.player.id}" }) { entry ->
                    PlayerValueRow(
                        rank = entry.rank,
                        player = entry.player,
                        detail = null,
                        value = Display.usd(entry.usd),
                        onClick = { onOpenPlayer(entry.player.id) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                if (state.nextOffset != null && state.entries.isNotEmpty()) {
                    item(key = "more") { LoadMoreButton(loading = state.loadingMore, onClick = viewModel::loadMore) }
                }
            }
        }
    }
}
