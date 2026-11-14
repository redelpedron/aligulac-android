package app.aligulite.ui.predict

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aligulite.data.api.AligulacApiException
import app.aligulite.data.repository.AligulacRepository
import app.aligulite.data.repository.RefreshResult
import app.aligulite.ui.model.userMessage
import app.aligulite.ui.picker.PickedPlayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PredictUiState(
    val mode: PredictMode = PredictMode.DUAL,
    val slots: List<PickedPlayer?> = List(PredictMode.DUAL.defaultSize) { null },
    val bestOf: Int = 3,
    val predicting: Boolean = false,
    val result: GroupPredictionUi? = null,
    val error: String? = null,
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
        mutableState.update { it.copy(bestOf = bestOf) }
        if (hadResult) predict()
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

    fun predict() {
        val current = mutableState.value
        val format = current.mode.format ?: return
        if (!current.complete) return
        val players = current.slots.map { it!!.id }
        predictionJob?.cancel()
        mutableState.update { it.copy(predicting = true, error = null) }
        predictionJob = viewModelScope.launch {
            try {
                val result = repository.predictGroup(format, players, current.bestOf).toUi(current.mode)
                mutableState.update { it.copy(predicting = false, result = result) }
            } catch (e: AligulacApiException) {
                mutableState.update {
                    it.copy(predicting = false, error = RefreshResult.Failed(e, hasCachedData = false).userMessage())
                }
            }
        }
    }

    /** Any change to the line-up invalidates the shown result. */
    private fun changeField(transform: (PredictUiState) -> PredictUiState) {
        predictionJob?.cancel()
        mutableState.update { transform(it).copy(result = null, error = null, predicting = false) }
    }

    companion object {
        val BEST_OF = listOf(1, 3, 5, 7)
    }
}
