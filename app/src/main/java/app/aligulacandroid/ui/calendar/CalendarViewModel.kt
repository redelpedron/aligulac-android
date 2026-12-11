package app.aligulacandroid.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aligulacandroid.R
import app.aligulacandroid.data.calendar.CalendarRepository
import app.aligulacandroid.domain.RemoteDataException
import app.aligulacandroid.ui.text.UiText
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CalendarUiState(
    val loading: Boolean = true,
    /** Null until the first load succeeds. */
    val calendar: CalendarUi? = null,
    /** Why there is nothing to show; only set while [calendar] is null. */
    val error: UiText? = null,
    /** e.g. "UTC+08:00": the zone the times are shown in. */
    val zoneLabel: String = "",
)

class CalendarViewModel(
    private val repository: CalendarRepository,
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val mutableState = MutableStateFlow(CalendarUiState())
    val state: StateFlow<CalendarUiState> = mutableState.asStateFlow()

    private val messageChannel = Channel<UiText>(Channel.BUFFERED)

    /** One-off snackbar messages. */
    val messages: Flow<UiText> = messageChannel.receiveAsFlow()

    private var loadJob: Job? = null

    init {
        load(force = false)
    }

    /** Pull-to-refresh. The repository still holds off if the feed was fetched under a minute ago. */
    fun refresh() = load(force = true)

    private fun load(force: Boolean) {
        loadJob?.cancel()
        mutableState.update { it.copy(loading = true) }
        loadJob = viewModelScope.launch {
            try {
                val feed = repository.calendar(force)
                val now = Instant.ofEpochMilli(clock())
                val ui = buildCalendarUi(feed.events, zone, now.atZone(zone).toLocalDate())
                mutableState.update {
                    it.copy(loading = false, calendar = ui, error = null, zoneLabel = utcOffsetLabel(zone, now))
                }
                // Saved events are on screen; only a pull-to-refresh hears that the update failed.
                if (force) feed.refreshError?.let { messageChannel.send(UiText.of(R.string.error_showing_saved_data, it.reason())) }
            } catch (e: RemoteDataException) {
                // Only reached with nothing cached to fall back on.
                mutableState.update { it.copy(loading = false, error = e.reason()) }
            }
        }
    }
}

private fun RemoteDataException.reason(): UiText = when (this) {
    is RemoteDataException.RateLimited -> UiText.of(R.string.error_tl_rate_limited)
    is RemoteDataException.Network -> UiText.of(R.string.error_tl_network)
    is RemoteDataException.Http -> UiText.of(R.string.error_tl_http, status)
    is RemoteDataException.Malformed -> UiText.of(R.string.error_tl_malformed)
}
