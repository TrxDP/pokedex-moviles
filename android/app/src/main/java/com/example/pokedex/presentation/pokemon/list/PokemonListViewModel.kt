package com.example.pokedex.presentation.pokemon.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pokedex.core.AppError
import com.example.pokedex.core.AppResult
import com.example.pokedex.data.repository.PokemonRepository
import com.example.pokedex.data.repository.RecentSearchesRepository
import com.example.pokedex.model.PokemonCatalog
import com.example.pokedex.model.PokemonFilter
import com.example.pokedex.model.PokemonSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ListMode { BROWSE, SEARCH }

data class PokemonListUiState(
    val mode: ListMode = ListMode.BROWSE,
    // Navegación paginada
    val items: List<PokemonSummary> = emptyList(),
    val isLoadingInitial: Boolean = false,
    val isLoadingMore: Boolean = false,
    val endReached: Boolean = false,
    val error: AppError? = null,
    val loadMoreError: AppError? = null,
    // Búsqueda
    val query: String = "",
    val submittedQuery: String = "",
    val queryTooShort: Boolean = false,
    val searchResults: List<PokemonSummary> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: AppError? = null,
    // Filtros (solo en modo navegación)
    val filter: PokemonFilter = PokemonFilter(),
    val availableTypes: List<String> = PokemonCatalog.TYPES,
    /** Total de Pokémon que cumplen el filtro activo (lo informa el backend). */
    val filteredCount: Int? = null,
)

/**
 * Listado incremental por offset (sin Paging 3), filtros por tipo y generación, y búsqueda por nombre.
 * El estado vive en el ViewModel: rotar la pantalla no reinicia la lista.
 */
@HiltViewModel
class PokemonListViewModel @Inject constructor(
    private val repository: PokemonRepository,
    private val recentSearchesRepository: RecentSearchesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PokemonListUiState())
    val uiState: StateFlow<PokemonListUiState> = _uiState.asStateFlow()

    /** Últimas búsquedas del usuario, guardadas en el dispositivo (DataStore). */
    val recentSearches: StateFlow<List<String>> = recentSearchesRepository.recent
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var nextOffset = 0
    private var pageJob: Job? = null
    private var searchJob: Job? = null

    init {
        loadInitial()
        loadTypes()
    }

    /** Lista de tipos del backend; si falla, se mantiene la lista conocida de la app. */
    private fun loadTypes() {
        viewModelScope.launch {
            val result = repository.getTypes()
            if (result is AppResult.Success && result.data.isNotEmpty()) {
                _uiState.update { it.copy(availableTypes = result.data) }
            }
        }
    }

    fun setTypeFilter(type: String?) = applyFilter(_uiState.value.filter.copy(type = type))

    fun setGenerationFilter(generation: Int?) = applyFilter(_uiState.value.filter.copy(generation = generation))

    fun clearFilters() = applyFilter(PokemonFilter())

    /** Cambiar un filtro reinicia el listado desde la primera página. */
    private fun applyFilter(filter: PokemonFilter) {
        if (filter == _uiState.value.filter) return
        _uiState.update { it.copy(filter = filter, filteredCount = null) }
        loadInitial()
    }

    fun loadInitial() {
        pageJob?.cancel()
        nextOffset = 0
        _uiState.update {
            it.copy(items = emptyList(), isLoadingInitial = true, isLoadingMore = false, endReached = false, error = null, loadMoreError = null)
        }
        pageJob = viewModelScope.launch { fetchNextPage(initial = true) }
    }

    /** Llamado al acercarse al final de la lista. Evita cargas concurrentes o innecesarias. */
    fun loadMore() {
        val state = _uiState.value
        val busy = pageJob?.isActive == true
        if (state.mode != ListMode.BROWSE || busy || state.endReached || state.loadMoreError != null || state.error != null) return
        _uiState.update { it.copy(isLoadingMore = true) }
        pageJob = viewModelScope.launch { fetchNextPage(initial = false) }
    }

    fun retryLoadMore() {
        _uiState.update { it.copy(loadMoreError = null) }
        loadMore()
    }

    private suspend fun fetchNextPage(initial: Boolean) {
        val filter = _uiState.value.filter
        when (val result = repository.getPokemonPage(offset = nextOffset, limit = PAGE_SIZE, filter = filter)) {
            is AppResult.Success -> {
                val page = result.data
                nextOffset += page.items.size
                _uiState.update { state ->
                    state.copy(
                        items = (state.items + page.items).distinctBy { it.id },
                        filteredCount = if (filter.isActive) page.total else null,
                        isLoadingInitial = false,
                        isLoadingMore = false,
                        endReached = !page.hasMore || page.items.isEmpty(),
                    )
                }
            }
            is AppResult.Failure -> _uiState.update {
                if (initial) {
                    it.copy(isLoadingInitial = false, error = result.error)
                } else {
                    it.copy(isLoadingMore = false, loadMoreError = result.error)
                }
            }
        }
    }

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(query = value, queryTooShort = false) }
        if (value.isBlank() && _uiState.value.mode == ListMode.SEARCH) clearSearch()
    }

    fun search() {
        val query = _uiState.value.query.trim()
        if (query.length < MIN_QUERY_LENGTH) {
            _uiState.update { it.copy(queryTooShort = query.isNotEmpty()) }
            return
        }
        searchJob?.cancel()
        _uiState.update {
            it.copy(mode = ListMode.SEARCH, submittedQuery = query, isSearching = true, searchError = null, searchResults = emptyList())
        }
        viewModelScope.launch { recentSearchesRepository.add(query) }
        searchJob = viewModelScope.launch {
            when (val result = repository.search(query)) {
                is AppResult.Success -> _uiState.update { it.copy(isSearching = false, searchResults = result.data) }
                is AppResult.Failure -> _uiState.update { it.copy(isSearching = false, searchError = result.error) }
            }
        }
    }

    /** Toca una búsqueda reciente: la escribe en el campo y la ejecuta. */
    fun searchRecent(query: String) {
        _uiState.update { it.copy(query = query, queryTooShort = false) }
        search()
    }

    fun clearRecentSearches() {
        viewModelScope.launch { recentSearchesRepository.clear() }
    }

    /** Vuelve al modo navegación conservando la lista paginada ya cargada. */
    fun clearSearch() {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                mode = ListMode.BROWSE,
                query = "",
                submittedQuery = "",
                queryTooShort = false,
                searchResults = emptyList(),
                isSearching = false,
                searchError = null,
            )
        }
    }

    fun retry() {
        if (_uiState.value.mode == ListMode.SEARCH) search() else loadInitial()
    }

    private companion object {
        const val PAGE_SIZE = 20
        const val MIN_QUERY_LENGTH = 2
    }
}
