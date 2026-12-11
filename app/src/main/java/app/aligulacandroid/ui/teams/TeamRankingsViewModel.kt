package app.aligulacandroid.ui.teams

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aligulacandroid.data.repository.AligulacRepository
import app.aligulacandroid.data.repository.PageSize
import app.aligulacandroid.domain.TeamSort
import app.aligulacandroid.ui.model.TeamRowUi
import app.aligulacandroid.ui.model.toTeamRows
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
import kotlinx.coroutines.launch

data class TeamRankingsUiState(
    val sort: TeamSort = TeamSort.ALL_KILL,
    val rows: List<TeamRowUi> = emptyList(),
    /** Rows stored for this sort, inactive teams included; drives paging. */
    val storedCount: Int = 0,
    val total: Int? = null,
    val refreshing: Boolean = false,
    val loadingMore: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TeamRankingsViewModel(private val repository: AligulacRepository) : ViewModel() {
    private val sort = MutableStateFlow(TeamSort.ALL_KILL)
    private val refreshing = MutableStateFlow(false)
    private val loadingMore = MutableStateFlow(false)
    private val messageChannel = Channel<UiText>(Channel.BUFFERED)

    val messages: Flow<UiText> = messageChannel.receiveAsFlow()

    val state: StateFlow<TeamRankingsUiState> = combine(
        sort,
        sort.flatMapLatest { repository.observeTeamRankings(it) },
        sort.flatMapLatest { repository.observeTeamRankingsTotal(it) },
        refreshing,
        loadingMore,
    ) { sort, rows, total, isRefreshing, isLoadingMore ->
        TeamRankingsUiState(
            sort = sort,
            rows = rows.toTeamRows(),
            storedCount = rows.size,
            total = total,
            refreshing = isRefreshing,
            loadingMore = isLoadingMore,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TeamRankingsUiState())

    init {
        viewModelScope.launch {
            sort.collectLatest { load(it, page = 0, force = false, indicator = refreshing) }
        }
    }

    fun selectSort(value: TeamSort) {
        sort.value = value
    }

    fun refresh() {
        viewModelScope.launch { load(sort.value, page = 0, force = true, indicator = refreshing) }
    }

    fun loadMore() {
        val current = state.value
        val total = current.total ?: return
        val stored = current.storedCount
        if (loadingMore.value || refreshing.value || stored >= total || stored % PAGE_SIZE != 0) return
        viewModelScope.launch { load(sort.value, page = stored / PAGE_SIZE, force = false, indicator = loadingMore) }
    }

    private suspend fun load(sort: TeamSort, page: Int, force: Boolean, indicator: MutableStateFlow<Boolean>) {
        indicator.value = true
        try {
            repository.refreshTeamRankings(sort, page, force).messageFor(userInitiated = force)?.let { messageChannel.send(it) }
        } finally {
            indicator.value = false
        }
    }

    private companion object {
        const val PAGE_SIZE = PageSize.TEAMS
    }
}
