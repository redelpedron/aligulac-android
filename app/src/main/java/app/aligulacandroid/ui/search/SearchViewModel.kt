package app.aligulacandroid.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aligulacandroid.data.repository.AligulacRepository
import app.aligulacandroid.data.settings.Favourite
import app.aligulacandroid.data.settings.FavouritesRepository
import app.aligulacandroid.domain.RemoteDataException
import app.aligulacandroid.domain.SearchResults
import app.aligulacandroid.ui.model.userMessage
import app.aligulacandroid.ui.text.UiText
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val searching: Boolean = false,
    val result: SearchResults? = null,
    val error: UiText? = null,
    val favourites: List<Favourite> = emptyList(),
)

private data class Outcome(val result: SearchResults? = null, val error: UiText? = null)

@OptIn(FlowPreview::class)
class SearchViewModel(
    private val repository: AligulacRepository,
    favourites: FavouritesRepository,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val searching = MutableStateFlow(false)
    private val outcome = MutableStateFlow(Outcome())

    val state: StateFlow<SearchUiState> = combine(query, searching, outcome, favourites.favourites) { q, busy, out, favs ->
        SearchUiState(query = q, searching = busy, result = out.result, error = out.error, favourites = favs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    init {
        viewModelScope.launch {
            // Wait for typing to pause, so a word costs one request rather than one per letter.
            query.debounce(DEBOUNCE_MILLIS)
                .map { it.trim() }
                .distinctUntilChanged()
                .collectLatest { q ->
                    if (q.length < MIN_QUERY) {
                        outcome.value = Outcome()
                        return@collectLatest
                    }
                    searching.value = true
                    try {
                        outcome.value = Outcome(result = repository.search(q))
                    } catch (e: RemoteDataException) {
                        outcome.value = Outcome(error = e.userMessage())
                    } finally {
                        searching.value = false
                    }
                }
        }
    }

    fun onQueryChange(value: String) {
        query.value = value
    }

    private companion object {
        const val DEBOUNCE_MILLIS = 350L
        const val MIN_QUERY = 2
    }
}
