package app.aligulacandroid.ui.results

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aligulacandroid.data.api.AligulacApiException
import app.aligulacandroid.data.repository.AligulacRepository
import app.aligulacandroid.data.repository.RefreshResult
import app.aligulacandroid.ui.model.ResultsUi
import app.aligulacandroid.ui.model.dayLabel
import app.aligulacandroid.ui.model.toUi
import app.aligulacandroid.ui.model.userMessage
import java.time.LocalDate
import kotlinx.coroutines.Job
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
        load(force = false)
    }

    private fun stateFor(date: LocalDate) = ResultsUiState(
        date = date,
        dateLabel = dayLabel(date),
        canGoForward = date.isBefore(repository.today()),
    )

    private fun load(force: Boolean) {
        loadJob?.cancel()
        val date = mutableState.value.date
        mutableState.update { it.copy(loading = true) }
        loadJob = viewModelScope.launch {
            try {
                val results = repository.results(date, force).toUi()
                mutableState.update { it.copy(loading = false, results = results, error = null) }
            } catch (e: AligulacApiException) {
                mutableState.update {
                    it.copy(loading = false, error = RefreshResult.Failed(e, hasCachedData = false).userMessage())
                }
            }
        }
    }
}
