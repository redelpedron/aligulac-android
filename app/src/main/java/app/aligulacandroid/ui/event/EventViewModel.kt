package app.aligulacandroid.ui.event

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aligulacandroid.data.api.AligulacApiException
import app.aligulacandroid.data.api.nextPageQuery
import app.aligulacandroid.data.repository.AligulacRepository
import app.aligulacandroid.data.repository.RefreshResult
import app.aligulacandroid.ui.model.EventUi
import app.aligulacandroid.ui.model.ResultMatchUi
import app.aligulacandroid.ui.model.toResultUi
import app.aligulacandroid.ui.model.toUi
import app.aligulacandroid.ui.model.userMessage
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
    val error: String? = null,
    /** Where the next page starts; null when everything is shown. */
    val nextPage: Map<String, String>? = null,
    val loadingMore: Boolean = false,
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
                        (it.matches + page.data.map { m -> m.toResultUi() }).distinctBy { m -> m.matchId }
                    } else {
                        it.matches
                    },
                    nextPage = if (page != null) page.page.nextPageQuery() else it.nextPage,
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
            val (eventDto, eventError) = event.await()
            val (page, matchesError) = matches.await()
            mutableState.update {
                it.copy(
                    loading = false,
                    event = eventDto?.toUi() ?: it.event,
                    matches = page?.data?.map { m -> m.toResultUi() } ?: it.matches,
                    totalMatches = page?.page?.total ?: it.totalMatches,
                    nextPage = if (page != null) page.page.nextPageQuery() else it.nextPage,
                    error = eventError ?: matchesError,
                )
            }
        }
    }

    private suspend fun <T> runCatchingApi(block: suspend () -> T): Pair<T?, String?> =
        try {
            block() to null
        } catch (e: AligulacApiException) {
            null to RefreshResult.Failed(e, hasCachedData = false).userMessage()
        }
}
