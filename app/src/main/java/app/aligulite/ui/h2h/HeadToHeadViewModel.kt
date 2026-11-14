package app.aligulite.ui.h2h

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aligulite.data.api.AligulacApiException
import app.aligulite.data.repository.AligulacRepository
import app.aligulite.data.repository.RefreshResult
import app.aligulite.ui.model.HeadToHeadUi
import app.aligulite.ui.model.MatchPredictionUi
import app.aligulite.ui.model.toUi
import app.aligulite.ui.model.userMessage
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

    fun selectBestOf(bestOf: Int) {
        if (bestOf == mutableState.value.bestOf && mutableState.value.prediction != null) return
        predict(bestOf)
    }

    private fun loadRecord(force: Boolean) {
        viewModelScope.launch {
            mutableState.update { it.copy(loading = true) }
            try {
                val record = repository.headToHead(playerA, playerB, force).toUi()
                mutableState.update { it.copy(loading = false, record = record, error = null) }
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
