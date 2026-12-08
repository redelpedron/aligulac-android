package app.aligulacandroid.ui.h2h

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aligulacandroid.data.api.AligulacApiException
import app.aligulacandroid.data.api.nextPageQuery
import app.aligulacandroid.data.repository.AligulacRepository
import app.aligulacandroid.data.repository.RefreshResult
import app.aligulacandroid.ui.model.HeadToHeadUi
import app.aligulacandroid.ui.model.MatchPredictionUi
import app.aligulacandroid.ui.model.PlayerMatchUi
import app.aligulacandroid.ui.model.toUi
import app.aligulacandroid.data.repository.toEntity
import app.aligulacandroid.ui.model.userMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HeadToHeadUiState(
    val loading: Boolean = true,
    val record: HeadToHeadUi? = null,
    val error: String? = null,
    /** Matches from pages after the first, appended by "Load more". */
    val moreMatches: List<PlayerMatchUi> = emptyList(),
    /** Where the next page starts; null when everything is shown. */
    val nextPage: Map<String, String>? = null,
    val loadingMore: Boolean = false,
    val bestOf: Int = 3,
    val predicting: Boolean = false,
    val prediction: MatchPredictionUi? = null,
    val predictionError: String? = null,
)

class HeadToHeadViewModel(
    private val playerA: Int,
    private val playerB: Int,
    private val repository: AligulacRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(HeadToHeadUiState())
    val state: StateFlow<HeadToHeadUiState> = mutableState.asStateFlow()

    private var predictionJob: Job? = null

    init {
        loadRecord(force = false)
        predict(mutableState.value.bestOf)
    }

    fun refresh() = loadRecord(force = true)

    fun loadMore() {
        val current = mutableState.value
        val next = current.nextPage ?: return
        if (current.loadingMore) return
        viewModelScope.launch {
            mutableState.update { it.copy(loadingMore = true) }
            try {
                val page = repository.headToHead(playerA, playerB, after = next)
                mutableState.update {
                    it.copy(
                        loadingMore = false,
                        moreMatches = it.moreMatches + page.data.map { m -> m.toEntity(fetchedAt = 0).toUi(playerA) },
                        nextPage = page.page.nextPageQuery(),
                    )
                }
            } catch (e: AligulacApiException) {
                mutableState.update { it.copy(loadingMore = false, error = e.describe()) }
            }
        }
    }

    fun selectBestOf(bestOf: Int) {
        if (bestOf == mutableState.value.bestOf && mutableState.value.prediction != null) return
        predict(bestOf)
    }

    private fun loadRecord(force: Boolean) {
        viewModelScope.launch {
            mutableState.update { it.copy(loading = true) }
            try {
                val dto = repository.headToHead(playerA, playerB, force = force)
                mutableState.update {
                    it.copy(
                        loading = false,
                        record = dto.toUi(),
                        error = null,
                        moreMatches = emptyList(),
                        nextPage = dto.page.nextPageQuery(),
                    )
                }
            } catch (e: AligulacApiException) {
                mutableState.update { it.copy(loading = false, error = e.describe()) }
            }
        }
    }

    private fun predict(bestOf: Int) {
        predictionJob?.cancel()
        mutableState.update { it.copy(bestOf = bestOf, predicting = true, predictionError = null) }
        predictionJob = viewModelScope.launch {
            try {
                val prediction = repository.predictMatch(playerA, playerB, bestOf).toUi(bestOf)
                mutableState.update { it.copy(predicting = false, prediction = prediction) }
            } catch (e: AligulacApiException) {
                mutableState.update { it.copy(predicting = false, prediction = null, predictionError = e.describe()) }
            }
        }
    }

    private fun AligulacApiException.describe(): String? =
        RefreshResult.Failed(this, hasCachedData = false).userMessage()

    companion object {
        val BEST_OF = listOf(1, 3, 5, 7)
    }
}
