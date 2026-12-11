package app.aligulacandroid.ui.teams

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aligulacandroid.data.repository.AligulacRepository
import app.aligulacandroid.data.repository.RefreshResult
import app.aligulacandroid.data.settings.Favourite
import app.aligulacandroid.data.settings.FavouritesRepository
import app.aligulacandroid.ui.model.TeamHeaderUi
import app.aligulacandroid.ui.model.TeamMemberUi
import app.aligulacandroid.ui.model.toUi
import app.aligulacandroid.ui.model.messageFor
import app.aligulacandroid.ui.text.UiText
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TeamUiState(
    val team: TeamHeaderUi? = null,
    val players: List<TeamMemberUi> = emptyList(),
    val staff: List<TeamMemberUi> = emptyList(),
    val refreshing: Boolean = false,
    val isFavourite: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TeamViewModel(
    private val teamId: Int,
    private val repository: AligulacRepository,
    private val favourites: FavouritesRepository,
) : ViewModel() {
    private val refreshing = MutableStateFlow(false)
    private val messageChannel = Channel<UiText>(Channel.BUFFERED)

    val messages: Flow<UiText> = messageChannel.receiveAsFlow()

    private val members = repository.observeTeamMembers(teamId)

    /** Cached detail rows of the roster, keyed by player id; ratings come from here. */
    private val details = members.flatMapLatest { list ->
        if (list.isEmpty()) flowOf(emptyMap()) else repository.observePlayers(list.map { it.playerId }).map { rows -> rows.associateBy { it.id } }
    }

    private var ratingsJob: Job? = null

    val state: StateFlow<TeamUiState> = combine(
        repository.observeTeam(teamId),
        members,
        details,
        refreshing,
        favourites.isFavourite(Favourite.Kind.TEAM, teamId),
    ) { team, members, details, isRefreshing, isFavourite ->
        val ui = members.map { it.toUi(details[it.playerId]) }
        TeamUiState(
            team = team?.toUi(),
            players = ui.filter { it.playing },
            staff = ui.filterNot { it.playing },
            refreshing = isRefreshing,
            isFavourite = isFavourite,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TeamUiState())

    init {
        load(force = false)
    }

    fun refresh() = load(force = true)

    fun toggleFavourite() {
        val team = state.value.team ?: return
        viewModelScope.launch {
            favourites.toggle(Favourite(Favourite.Kind.TEAM, team.id, team.name))
        }
    }

    private fun load(force: Boolean) {
        viewModelScope.launch {
            refreshing.value = true
            try {
                repository.refreshTeam(teamId, force).messageFor(userInitiated = force)?.let { messageChannel.send(it) }
            } finally {
                refreshing.value = false
            }
            fetchRosterRatings()
        }
    }

    /**
     * The API has no batch lookup, so ratings come one player detail at a time, through the
     * request gate and the per-player cache (players fetched recently cost nothing). Stops at the
     * first failure rather than queueing a run of doomed requests.
     */
    private fun fetchRosterRatings() {
        ratingsJob?.cancel()
        ratingsJob = viewModelScope.launch {
            val ids = repository.observeTeamMembers(teamId).first()
                .filter { it.playing }
                .map { it.playerId }
            for (id in ids) {
                if (repository.refreshPlayer(id) is RefreshResult.Failed) break
            }
        }
    }
}
