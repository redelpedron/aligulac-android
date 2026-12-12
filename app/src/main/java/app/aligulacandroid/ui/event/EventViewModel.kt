package app.aligulacandroid.ui.event

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aligulacandroid.data.repository.AligulacRepository
import app.aligulacandroid.domain.PageCursor
import app.aligulacandroid.domain.RemoteDataException
import app.aligulacandroid.ui.model.EventUi
import app.aligulacandroid.ui.model.ResultMatchUi
import app.aligulacandroid.ui.model.toResultUi
import app.aligulacandroid.ui.model.toUi
import app.aligulacandroid.ui.model.userMessage
import app.aligulacandroid.ui.text.UiText
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EventUiState(
    val loading: Boolean = true,
    val event: EventUi? = null,
    val matches: List<ResultMatchUi> = emptyList(),
    val totalMatches: Int? = null,
    val error: UiText? = null,
    /** Where the next page starts; null when everything is shown. */
    val nextPage: PageCursor? = null,
    val loadingMore: Boolean = false,
    /** The events directly below this one, to browse down the tree. */
    val children: List<EventUi> = emptyList(),
)

class EventViewModel(
    private val eventId: Int,
    private val repository: AligulacRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(EventUiState())
    val state: StateFlow<EventUiState> = mutableState.asStateFlow()

    init {
        load(force = false)
    }

    fun refresh() = load(force = true)

    fun loadMore() {
        val current = mutableState.value
        val next = current.nextPage ?: return
        if (current.loadingMore) return
        viewModelScope.launch {
            mutableState.update { it.copy(loadingMore = true) }
            val (page, error) = runCatchingApi { repository.eventMatches(eventId, after = next) }
            mutableState.update {
                it.copy(
                    loadingMore = false,
                    // Pages can overlap when matches are added between requests; keys must stay unique.
                    matches = if (page != null) {
                        (it.matches + page.matches.map { m -> m.toResultUi() }).distinctBy { m -> m.matchId }
                    } else {
                        it.matches
                    },
                    nextPage = if (page != null) page.next else it.nextPage,
                    error = error ?: it.error,
                )
            }
        }
    }

    private fun load(force: Boolean) {
        viewModelScope.launch {
            mutableState.update { it.copy(loading = true) }
            // Detail and matches are independent; a failure in one still shows the other.
            val event = async { runCatchingApi { repository.event(eventId, force) } }
            val matches = async { runCatchingApi { repository.eventMatches(eventId, force = force) } }
            val (loadedEvent, eventError) = event.await()
            // Rounds are leaves of the tree; asking for their children would always come back empty.
            val (children, _) = if (loadedEvent?.type == "round") {
                emptyList<app.aligulacandroid.domain.Event>() to null
            } else {
                runCatchingApi { repository.eventChildren(eventId, force) }
            }
            val (page, matchesError) = matches.await()
            mutableState.update {
                it.copy(
                    loading = false,
                    event = loadedEvent?.toUi() ?: it.event,
                    children = children?.map { c -> c.toUi() } ?: it.children,
                    matches = page?.matches?.map { m -> m.toResultUi() } ?: it.matches,
                    totalMatches = page?.total ?: it.totalMatches,
                    nextPage = if (page != null) page.next else it.nextPage,
                    error = eventError ?: matchesError,
                )
            }
        }
    }

    private suspend fun <T> runCatchingApi(block: suspend () -> T): Pair<T?, UiText?> =
        try {
            block() to null
        } catch (e: RemoteDataException) {
            null to e.userMessage()
        }
}
