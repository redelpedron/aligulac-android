package app.aligulacandroid.ui.predict

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aligulacandroid.data.repository.AligulacRepository
import app.aligulacandroid.domain.EnteredResult
import app.aligulacandroid.domain.RemoteDataException
import app.aligulacandroid.ui.model.userMessage
import app.aligulacandroid.ui.picker.PickedPlayer
import app.aligulacandroid.ui.text.UiText
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PredictUiState(
    val mode: PredictMode = PredictMode.DUAL,
    val slots: List<PickedPlayer?> = List(PredictMode.DUAL.defaultSize) { null },
    val bestOf: Int = 3,
    /** Matches already played, fed into the simulation. */
    val results: List<EnteredResult> = emptyList(),
    val predicting: Boolean = false,
    val result: GroupPredictionUi? = null,
    val error: UiText? = null,
) {
    val complete: Boolean get() = slots.isComplete()
}

class PredictViewModel(private val repository: AligulacRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(PredictUiState())
    val state: StateFlow<PredictUiState> = mutableState.asStateFlow()

    /** Slot waiting for the player picker's answer. */
    private var pendingSlot: Int? = null
    private var predictionJob: Job? = null

    fun selectMode(mode: PredictMode) {
        if (mode == mutableState.value.mode) return
        changeField { it.copy(mode = mode, slots = it.slots.resized(mode.defaultSize)) }
    }

    fun selectBestOf(bestOf: Int) {
        val hadResult = mutableState.value.result != null
        // Entered scores belong to the old match length, so they go.
        mutableState.update { it.copy(bestOf = bestOf, results = emptyList()) }
        if (hadResult) predict()
    }

    /** Enter (or with null, clear) the final score of match [matchId], then re-run the simulation. */
    fun setResult(matchId: String, score: Pair<Int, Int>?) {
        mutableState.update { state ->
            val others = state.results.filterNot { it.matchId == matchId }
            state.copy(results = if (score == null) others else others + EnteredResult(matchId, score.first, score.second))
        }
        // Scores tend to be entered several in a row; simulate once they stop changing.
        predict(settleMillis = RESULT_SETTLE_MILLIS)
    }

    fun grow() = changeField { it.copy(slots = it.slots.resized(it.mode.grown(it.slots.size))) }

    fun shrink() = changeField { it.copy(slots = it.slots.resized(it.mode.shrunk(it.slots.size))) }

    fun requestPick(slot: Int) {
        pendingSlot = slot
    }

    /** The picker's answer; fills the slot that asked, or the first empty one. */
    fun onPicked(player: PickedPlayer) {
        val slots = mutableState.value.slots
        val target = pendingSlot?.takeIf { it in slots.indices } ?: slots.indexOfFirst { it == null }
        pendingSlot = null
        if (target < 0) return
        changeField { it.copy(slots = it.slots.toMutableList().also { list -> list[target] = player }) }
    }

    fun clearSlot(slot: Int) = changeField {
        it.copy(slots = it.slots.toMutableList().also { list -> if (slot in list.indices) list[slot] = null })
    }

    fun predict() = predict(settleMillis = 0)

    private fun predict(settleMillis: Long) {
        val current = mutableState.value
        val format = current.mode.format ?: return
        if (!current.complete) return
        val players = current.slots.map { it!!.id }
        predictionJob?.cancel()
        mutableState.update { it.copy(predicting = true, error = null) }
        predictionJob = viewModelScope.launch {
            if (settleMillis > 0) delay(settleMillis)
            try {
                val result = repository.predictGroup(format, players, current.bestOf, current.results)
                    .toUi(current.mode, current.results)
                mutableState.update { it.copy(predicting = false, result = result) }
            } catch (e: RemoteDataException) {
                mutableState.update { it.copy(predicting = false, error = e.userMessage()) }
            }
        }
    }

    /** Any change to the line-up invalidates the shown result. */
    private fun changeField(transform: (PredictUiState) -> PredictUiState) {
        predictionJob?.cancel()
        mutableState.update { transform(it).copy(result = null, error = null, predicting = false, results = emptyList()) }
    }

    companion object {
        val BEST_OF = listOf(1, 3, 5, 7)
        private const val RESULT_SETTLE_MILLIS = 400L
    }
}
