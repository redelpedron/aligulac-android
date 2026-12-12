package app.aligulacandroid.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aligulacandroid.data.repository.AligulacRepository
import app.aligulacandroid.data.repository.PageSize
import app.aligulacandroid.data.repository.RefreshResult
import app.aligulacandroid.data.repository.hasData
import app.aligulacandroid.data.settings.Favourite
import app.aligulacandroid.data.settings.FavouritesRepository
import app.aligulacandroid.ui.model.PlayerHeaderUi
import app.aligulacandroid.ui.model.PlayerMatchUi
import app.aligulacandroid.ui.model.toUi
import app.aligulacandroid.ui.model.messageFor
import app.aligulacandroid.ui.model.userMessage
import app.aligulacandroid.domain.RatingPoint
import app.aligulacandroid.domain.RemoteDataException
import app.aligulacandroid.ui.text.UiText
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlayerUiState(
    val player: PlayerHeaderUi? = null,
    val matches: List<PlayerMatchUi> = emptyList(),
    val totalMatches: Int? = null,
    val refreshing: Boolean = false,
    val loadingMore: Boolean = false,
    val isFavourite: Boolean = false,
    /** Rating per period, oldest first; empty until loaded or for a player never rated. */
    val history: List<RatingPoint> = emptyList(),
    /** A period and its start date, to put dates on the history; null until the latest period is known. */
    val periodAnchor: Pair<Int, LocalDate>? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModel(
    private val playerId: Int,
    private val repository: AligulacRepository,
    private val favourites: FavouritesRepository,
) : ViewModel() {
    /** How many 50-match pages the list shows. */
    private val pages = MutableStateFlow(1)
    private val refreshing = MutableStateFlow(false)
    private val loadingMore = MutableStateFlow(false)
    private val messageChannel = Channel<UiText>(Channel.BUFFERED)
    private val history = MutableStateFlow<List<RatingPoint>>(emptyList())

    val messages: Flow<UiText> = messageChannel.receiveAsFlow()

    val state: StateFlow<PlayerUiState> = combine(
        repository.observePlayer(playerId),
        pages.flatMapLatest { repository.observePlayerMatches(playerId, it * PAGE_SIZE) },
        repository.observePlayerMatchesTotal(playerId),
        combine(refreshing, loadingMore) { a, b -> a to b },
        combine(favourites.isFavourite(Favourite.Kind.PLAYER, playerId), history, repository.observeLatestPeriod()) { a, b, c ->
            Triple(a, b, c)
        },
    ) { player, matches, total, (isRefreshing, isLoadingMore), (isFavourite, ratings, period) ->
        PlayerUiState(
            history = ratings,
            periodAnchor = period?.startDate?.let { start ->
                runCatching { LocalDate.parse(start) }.getOrNull()?.let { period.id to it }
            },
            player = player?.toUi(),
            matches = matches.map { it.toUi(playerId) },
            totalMatches = total,
            refreshing = isRefreshing,
            loadingMore = isLoadingMore,
            isFavourite = isFavourite,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayerUiState())

    init {
        refreshAll(force = false)
    }

    fun refresh() = refreshAll(force = true)

    fun toggleFavourite() {
        val player = state.value.player ?: return
        viewModelScope.launch {
            favourites.toggle(Favourite(Favourite.Kind.PLAYER, player.id, player.tag, player.race, player.country))
        }
    }

    fun loadMore() {
        val current = state.value
        val total = current.totalMatches ?: return
        val shown = pages.value * PAGE_SIZE
        if (loadingMore.value || refreshing.value || current.matches.size < shown || shown >= total) return
        viewModelScope.launch {
            loadingMore.value = true
            try {
                val result = repository.refreshPlayerMatches(playerId, page = pages.value, force = false)
                report(result)
                // Count the page only once its rows are cached. Counting a page that failed with
                // nothing stored would leave fewer rows than `pages` asks for, and the size check
                // above would then refuse every later attempt, so scrolling down could never retry.
                if (result.hasData) pages.value += 1
            } finally {
                loadingMore.value = false
            }
        }
    }

    private fun refreshAll(force: Boolean) {
        viewModelScope.launch {
            refreshing.value = true
            try {
                coroutineScope {
                    val detail = async { repository.refreshPlayer(playerId, force) }
                    val matches = async { repository.refreshPlayerMatches(playerId, page = 0, force = force) }
                    // The chart is extra: if it can't load, the rest of the page still shows, without a message.
                    viewModelScope.launch {
                        try {
                            history.value = repository.ratingHistory(playerId, force)
                        } catch (_: RemoteDataException) {
                            // Keep whatever was shown before.
                        }
                    }
                    // One message is enough when both fail for the same reason.
                    listOf(detail.await(), matches.await()).firstNotNullOfOrNull { it.messageFor(userInitiated = force) }
                        ?.let { messageChannel.send(it) }
                }
            } finally {
                refreshing.value = false
            }
        }
    }

    private suspend fun report(result: RefreshResult) {
        result.userMessage()?.let { messageChannel.send(it) }
    }

    private companion object {
        const val PAGE_SIZE = PageSize.PLAYER_MATCHES
    }
}
