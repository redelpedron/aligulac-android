package app.aligulacandroid.ui.results

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aligulacandroid.data.repository.AligulacRepository
import app.aligulacandroid.domain.RemoteDataException
import app.aligulacandroid.ui.model.ResultsUi
import app.aligulacandroid.ui.model.dayLabel
import app.aligulacandroid.ui.model.toUi
import app.aligulacandroid.ui.model.userMessage
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ResultsUiState(
    val date: LocalDate,
    val dateLabel: String,
    val loading: Boolean = true,
    /** Results for [date]; null while loading or when the day failed to load. */
    val results: ResultsUi? = null,
    val error: String? = null,
    val canGoForward: Boolean = false,
)

class ResultsViewModel(private val repository: AligulacRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(stateFor(repository.today()))
    val state: StateFlow<ResultsUiState> = mutableState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load(force = false)
    }

    /** Previous day with results (as the server reports it), else simply the day before. */
    fun previous() {
        val current = mutableState.value
        show(current.results?.previousDate ?: current.date.minusDays(1))
    }

    fun next() {
        val current = mutableState.value
        val target = current.results?.nextDate ?: current.date.plusDays(1)
        show(minOf(target, repository.today()))
    }

    fun today() = show(repository.today())

    fun refresh() = load(force = true)

    private fun show(date: LocalDate) {
        if (date == mutableState.value.date && mutableState.value.results != null) return
        mutableState.value = stateFor(date)
        // Paging through days with quick taps should fetch only the day the user stops on: each
        // tap cancels the previous wait, so skipped days cost no request.
        load(force = false, settleMillis = NAVIGATION_SETTLE_MILLIS)
    }

    private fun stateFor(date: LocalDate) = ResultsUiState(
        date = date,
        dateLabel = dayLabel(date),
        canGoForward = date.isBefore(repository.today()),
    )

    private fun load(force: Boolean, settleMillis: Long = 0) {
        loadJob?.cancel()
        val date = mutableState.value.date
        mutableState.update { it.copy(loading = true) }
        loadJob = viewModelScope.launch {
            if (settleMillis > 0) delay(settleMillis)
            try {
                val results = repository.results(date, force).toUi()
                mutableState.update { it.copy(loading = false, results = results, error = null) }
            } catch (e: RemoteDataException) {
                mutableState.update { it.copy(loading = false, error = e.userMessage()) }
            }
        }
    }

    private companion object {
        const val NAVIGATION_SETTLE_MILLIS = 300L
    }
}
