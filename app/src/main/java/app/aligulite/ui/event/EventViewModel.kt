package app.aligulite.ui.event

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aligulite.data.api.AligulacApiException
import app.aligulite.data.repository.AligulacRepository
import app.aligulite.data.repository.RefreshResult
import app.aligulite.ui.model.EventUi
import app.aligulite.ui.model.ResultMatchUi
import app.aligulite.ui.model.toResultUi
import app.aligulite.ui.model.toUi
import app.aligulite.ui.model.userMessage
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

    private fun load(force: Boolean) {
        viewModelScope.launch {
            mutableState.update { it.copy(loading = true) }
            // Detail and matches are independent; a failure in one still shows the other.
            val event = async { runCatchingApi { repository.event(eventId, force) } }
            val matches = async { runCatchingApi { repository.eventMatches(eventId, force) } }
            val (eventDto, eventError) = event.await()
            val (page, matchesError) = matches.await()
            mutableState.update {
                it.copy(
                    loading = false,
                    event = eventDto?.toUi() ?: it.event,
                    matches = page?.data?.map { m -> m.toResultUi() } ?: it.matches,
                    totalMatches = page?.page?.total ?: it.totalMatches,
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
