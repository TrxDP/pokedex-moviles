package com.example.pokedex.presentation.pokemon.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.pokedex.R
import com.example.pokedex.core.AppError
import com.example.pokedex.core.AppResult
import com.example.pokedex.data.repository.FavoritesRepository
import com.example.pokedex.data.repository.PokemonRepository
import com.example.pokedex.model.PokemonDetail
import com.example.pokedex.navigation.Routes
import com.example.pokedex.presentation.common.Formatters
import com.example.pokedex.presentation.common.UiEvent
import com.example.pokedex.presentation.common.toMessageRes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface DetailContent {
    data object Loading : DetailContent
    data class Success(val pokemon: PokemonDetail) : DetailContent
    data class Error(val error: AppError) : DetailContent
}

enum class FavoriteStatus { LOADING, FAVORITE, NOT_FAVORITE, ERROR }

data class PokemonDetailUiState(
    val pokemonId: Int,
    val content: DetailContent = DetailContent.Loading,
    val favoriteStatus: FavoriteStatus = FavoriteStatus.LOADING,
    val isTogglingFavorite: Boolean = false,
)

/**
 * Detalle de un Pokémon + estado de favorito (cargados EN PARALELO).
 * Alternar favorito no es optimista: el icono cambia solo cuando el backend confirma.
 */
@HiltViewModel
class PokemonDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val pokemonRepository: PokemonRepository,
    private val favoritesRepository: FavoritesRepository,
) : ViewModel() {

    private val pokemonId: Int = savedStateHandle.toRoute<Routes.PokemonDetail>().id

    private val _uiState = MutableStateFlow(PokemonDetailUiState(pokemonId = pokemonId))
    val uiState: StateFlow<PokemonDetailUiState> = _uiState.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events: Flow<UiEvent> = _events.receiveAsFlow()

    init {
        loadDetail()
        loadFavoriteStatus()
    }

    fun loadDetail() {
        _uiState.update { it.copy(content = DetailContent.Loading) }
        viewModelScope.launch {
            val content = when (val result = pokemonRepository.getPokemon(pokemonId)) {
                is AppResult.Success -> DetailContent.Success(result.data)
                is AppResult.Failure -> DetailContent.Error(result.error)
            }
            _uiState.update { it.copy(content = content) }
        }
    }

    /** Un fallo aquí no bloquea el detalle: el corazón queda en ERROR y permite reintentar. */
    private fun loadFavoriteStatus() {
        _uiState.update { it.copy(favoriteStatus = FavoriteStatus.LOADING) }
        viewModelScope.launch {
            val status = when (val result = favoritesRepository.getFavorite(pokemonId)) {
                is AppResult.Success -> if (result.data != null) FavoriteStatus.FAVORITE else FavoriteStatus.NOT_FAVORITE
                is AppResult.Failure -> FavoriteStatus.ERROR
            }
            _uiState.update { it.copy(favoriteStatus = status) }
        }
    }

    fun onFavoriteClick() {
        val state = _uiState.value
        if (state.isTogglingFavorite) return
        when (state.favoriteStatus) {
            FavoriteStatus.LOADING -> return
            FavoriteStatus.ERROR -> loadFavoriteStatus()
            FavoriteStatus.FAVORITE -> removeFavorite()
            FavoriteStatus.NOT_FAVORITE -> addFavorite()
        }
    }

    private fun addFavorite() {
        _uiState.update { it.copy(isTogglingFavorite = true) }
        viewModelScope.launch {
            when (val result = favoritesRepository.add(pokemonId)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isTogglingFavorite = false, favoriteStatus = FavoriteStatus.FAVORITE) }
                    _events.send(UiEvent.ShowMessage(R.string.favorite_added, listOf(displayName())))
                }
                is AppResult.Failure -> {
                    // 409: ya era favorito (p. ej. desde otro dispositivo) -> se sincroniza el icono.
                    val alreadyFavorite = result.error is AppError.Conflict
                    _uiState.update {
                        it.copy(
                            isTogglingFavorite = false,
                            favoriteStatus = if (alreadyFavorite) FavoriteStatus.FAVORITE else it.favoriteStatus,
                        )
                    }
                    _events.send(UiEvent.ShowMessage(result.error.toMessageRes()))
                }
            }
        }
    }

    private fun removeFavorite() {
        _uiState.update { it.copy(isTogglingFavorite = true) }
        viewModelScope.launch {
            when (val result = favoritesRepository.remove(pokemonId)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isTogglingFavorite = false, favoriteStatus = FavoriteStatus.NOT_FAVORITE) }
                    _events.send(UiEvent.ShowMessage(R.string.favorite_removed, listOf(displayName())))
                }
                is AppResult.Failure -> {
                    _uiState.update { it.copy(isTogglingFavorite = false) }
                    _events.send(UiEvent.ShowMessage(result.error.toMessageRes()))
                }
            }
        }
    }

    private fun displayName(): String =
        (_uiState.value.content as? DetailContent.Success)?.pokemon?.name?.let(Formatters::displayName)
            ?: Formatters.pokemonNumber(pokemonId)
}
