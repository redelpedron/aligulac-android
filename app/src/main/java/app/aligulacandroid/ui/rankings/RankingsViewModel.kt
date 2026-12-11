package app.aligulacandroid.ui.rankings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aligulacandroid.data.repository.AligulacRepository
import app.aligulacandroid.data.repository.PageSize
import app.aligulacandroid.data.repository.RankingFilter
import app.aligulacandroid.domain.Period
import app.aligulacandroid.ui.model.RankingRowUi
import app.aligulacandroid.ui.model.toUi
import app.aligulacandroid.ui.model.messageFor
import app.aligulacandroid.ui.text.UiText
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RankingsUiState(
    /** Selected race filter; null = all races. */
    val race: String? = null,
    val rows: List<RankingRowUi> = emptyList(),
    /** Length of the list server-side, once known. */
    val total: Int? = null,
    val period: Period? = null,
    val refreshing: Boolean = false,
    val loadingMore: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class RankingsViewModel(private val repository: AligulacRepository) : ViewModel() {
    private val race = MutableStateFlow<String?>(null)
    private val refreshing = MutableStateFlow(false)
    private val loadingMore = MutableStateFlow(false)
    private val messageChannel = Channel<UiText>(Channel.BUFFERED)

    /** One-off snackbar messages. */
    val messages: Flow<UiText> = messageChannel.receiveAsFlow()

    private val filter = race.map { RankingFilter(race = it) }

    val state: StateFlow<RankingsUiState> = combine(
        race,
        filter.flatMapLatest { repository.observeRankings(it) },
        filter.flatMapLatest { repository.observeRankingsTotal(it) },
        repository.observeLatestPeriod(),
        combine(refreshing, loadingMore) { a, b -> a to b },
    ) { race, rows, total, period, (isRefreshing, isLoadingMore) ->
        RankingsUiState(
            race = race,
            rows = rows.map { it.toUi() },
            total = total,
            period = period,
            refreshing = isRefreshing,
            loadingMore = isLoadingMore,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RankingsUiState())

    init {
        // Opening the screen or switching filter: show the cache at once, refresh only if stale.
        viewModelScope.launch {
            race.collectLatest { load(RankingFilter(race = it), page = 0, force = false, indicator = refreshing) }
        }
    }

    fun selectRace(value: String?) {
        race.value = value
    }

    /** Pull-to-refresh. The cache still holds off if the list was fetched under a minute ago. */
    fun refresh() {
        viewModelScope.launch { load(currentFilter(), page = 0, force = true, indicator = refreshing) }
    }

    /** Called as the list nears its end; fetches the next 40 if the server has more. */
    fun loadMore() {
        val current = state.value
        val total = current.total ?: return
        val loaded = current.rows.size
        if (loadingMore.value || refreshing.value || loaded >= total || loaded % PAGE_SIZE != 0) return
        viewModelScope.launch { load(currentFilter(), page = loaded / PAGE_SIZE, force = false, indicator = loadingMore) }
    }

    private fun currentFilter() = RankingFilter(race = race.value)

    private suspend fun load(filter: RankingFilter, page: Int, force: Boolean, indicator: MutableStateFlow<Boolean>) {
        indicator.value = true
        try {
            repository.refreshRankings(filter, page, force).messageFor(userInitiated = force)?.let { messageChannel.send(it) }
        } finally {
            indicator.value = false
        }
    }

    private companion object {
        const val PAGE_SIZE = PageSize.RANKINGS
    }
}
