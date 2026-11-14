package app.aligulite.ui.teams

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aligulite.data.repository.AligulacRepository
import app.aligulite.data.settings.Favourite
import app.aligulite.data.settings.FavouritesRepository
import app.aligulite.ui.model.TeamHeaderUi
import app.aligulite.ui.model.TeamMemberUi
import app.aligulite.ui.model.toUi
import app.aligulite.ui.model.userMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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

class TeamViewModel(
    private val teamId: Int,
    private val repository: AligulacRepository,
    private val favourites: FavouritesRepository,
) : ViewModel() {
    private val refreshing = MutableStateFlow(false)
    private val messageChannel = Channel<String>(Channel.BUFFERED)

    val messages: Flow<String> = messageChannel.receiveAsFlow()

    val state: StateFlow<TeamUiState> = combine(
        repository.observeTeam(teamId),
        repository.observeTeamMembers(teamId),
        refreshing,
        favourites.isFavourite(Favourite.Kind.TEAM, teamId),
    ) { team, members, isRefreshing, isFavourite ->
        val ui = members.map { it.toUi() }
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
                repository.refreshTeam(teamId, force).userMessage()?.let { messageChannel.send(it) }
            } finally {
                refreshing.value = false
            }
        }
    }
}
