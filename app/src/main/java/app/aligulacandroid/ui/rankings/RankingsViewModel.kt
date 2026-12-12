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
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RankingsUiState(
    /** Selected race filter; null = all races. */
    val race: String? = null,
    /** ISO country code; null = all countries. */
    val country: String? = null,
    /** vp, vt or vz; null = overall. */
    val matchup: String? = null,
    /** The period shown: the latest, or the past one picked. */
    val period: Period? = null,
    /** Whether a past period is shown rather than the current list. */
    val isPastPeriod: Boolean = false,
    val rows: List<RankingRowUi> = emptyList(),
    /** Length of the list server-side, once known. */
    val total: Int? = null,
    val refreshing: Boolean = false,
    val loadingMore: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class RankingsViewModel(private val repository: AligulacRepository) : ViewModel() {
    private val filter = MutableStateFlow(RankingFilter())

    /** The picked past period, with its dates when known; null for the current list. */
    private val pastPeriod = MutableStateFlow<Period?>(null)
    private val refreshing = MutableStateFlow(false)
    private val loadingMore = MutableStateFlow(false)
    private val messageChannel = Channel<UiText>(Channel.BUFFERED)
    private val latestPeriod = repository.observeLatestPeriod().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** One-off snackbar messages. */
    val messages: Flow<UiText> = messageChannel.receiveAsFlow()

    val state: StateFlow<RankingsUiState> = combine(
        filter,
        filter.flatMapLatest { repository.observeRankings(it) },
        filter.flatMapLatest { repository.observeRankingsTotal(it) },
        combine(latestPeriod, pastPeriod) { latest, past -> past ?: latest },
        combine(refreshing, loadingMore) { a, b -> a to b },
    ) { filter, rows, total, period, (isRefreshing, isLoadingMore) ->
        RankingsUiState(
            race = filter.race,
            country = filter.country,
            matchup = filter.matchup,
            period = period,
            isPastPeriod = filter.period != null,
            rows = rows.map { it.toUi() },
            total = total,
            refreshing = isRefreshing,
            loadingMore = isLoadingMore,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RankingsUiState())

    init {
        // Opening the screen or switching filter: show the cache at once, refresh only if stale.
        viewModelScope.launch {
            filter.collectLatest { load(it, page = 0, force = false, indicator = refreshing) }
        }
    }

    fun selectRace(value: String?) = filter.update { it.copy(race = value) }

    fun selectCountry(value: String?) = filter.update { it.copy(country = value) }

    fun selectMatchup(value: String?) = filter.update { it.copy(matchup = value) }

    /** Shows a past period's list; null goes back to the current one. */
    fun selectPeriod(period: Period?) {
        // Picking the newest period is the same as the current list.
        val past = period?.takeIf { it.id != latestPeriod.value?.id }
        pastPeriod.value = past
        filter.update { it.copy(period = past?.id) }
    }

    /** Applies a whole filter at once, as an aligulac.com link describes it. */
    fun applyFilter(period: Int?, race: String?, country: String?, matchup: String?) {
        pastPeriod.value = period?.let { Period(id = it, startDate = null, endDate = null) }
        filter.value = RankingFilter(race = race, country = country, matchup = matchup, period = period)
    }

    /** Pull-to-refresh. The cache still holds off if the list was fetched under a minute ago. */
    fun refresh() {
        viewModelScope.launch { load(filter.value, page = 0, force = true, indicator = refreshing) }
    }

    /** Called as the list nears its end; fetches the next 40 if the server has more. */
    fun loadMore() {
        val current = state.value
        val total = current.total ?: return
        val loaded = current.rows.size
        if (loadingMore.value || refreshing.value || loaded >= total || loaded % PAGE_SIZE != 0) return
        viewModelScope.launch { load(filter.value, page = loaded / PAGE_SIZE, force = false, indicator = loadingMore) }
    }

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
