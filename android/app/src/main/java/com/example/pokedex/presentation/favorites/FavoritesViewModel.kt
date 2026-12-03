package com.example.pokedex.presentation.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pokedex.R
import com.example.pokedex.core.AppError
import com.example.pokedex.core.AppResult
import com.example.pokedex.data.repository.FavoritesRepository
import com.example.pokedex.model.Favorite
import com.example.pokedex.presentation.common.Formatters
import com.example.pokedex.presentation.common.UiEvent
import com.example.pokedex.presentation.common.toMessageRes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FavoritesUiState(
    val favorites: List<Favorite> = emptyList(),
    val isLoading: Boolean = false,
    val hasLoaded: Boolean = false,
    val error: AppError? = null,
    /** true si la lista viene de la copia local porque no hay conexión con el backend. */
    val isOffline: Boolean = false,
    /** Favorito cuyo diálogo de edición está abierto. */
    val editing: Favorite? = null,
    val isSaving: Boolean = false,
    /** Favorito pendiente de confirmación de borrado. */
    val pendingDelete: Favorite? = null,
)

/**
 * Lista de favoritos del usuario. El backend es la única fuente de verdad:
 * la lista se recarga cada vez que se muestra la pantalla (sin caché local).
 */
@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val repository: FavoritesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FavoritesUiState())
    val uiState: StateFlow<FavoritesUiState> = _uiState.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events: Flow<UiEvent> = _events.receiveAsFlow()

    private var refreshJob: Job? = null

    fun refresh() {
        if (refreshJob?.isActive == true) return
        _uiState.update { it.copy(isLoading = true, error = null) }
        refreshJob = viewModelScope.launch {
            when (val result = repository.getFavorites()) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        favorites = result.data.items,
                        isLoading = false,
                        hasLoaded = true,
                        isOffline = result.data.fromCache,
                    )
                }
                is AppResult.Failure -> {
                    _uiState.update { it.copy(isLoading = false, error = result.error) }
                    // Si ya había lista visible, se mantiene y el error se avisa con un Snackbar.
                    if (_uiState.value.hasLoaded) _events.send(UiEvent.ShowMessage(result.error.toMessageRes()))
                }
            }
        }
    }

    fun requestDelete(favorite: Favorite) = _uiState.update { it.copy(pendingDelete = favorite) }

    fun cancelDelete() = _uiState.update { it.copy(pendingDelete = null) }

    fun confirmDelete() {
        val favorite = _uiState.value.pendingDelete ?: return
        _uiState.update { it.copy(pendingDelete = null) }
        viewModelScope.launch {
            when (val result = repository.remove(favorite.pokemonId)) {
                is AppResult.Success -> {
                    _uiState.update { state -> state.copy(favorites = state.favorites.filterNot { it.pokemonId == favorite.pokemonId }) }
                    _events.send(UiEvent.ShowMessage(R.string.favorite_removed, listOf(Formatters.displayName(favorite.name))))
                }
                is AppResult.Failure -> _events.send(UiEvent.ShowMessage(result.error.toMessageRes()))
            }
        }
    }

    fun startEdit(favorite: Favorite) = _uiState.update { it.copy(editing = favorite) }

    fun cancelEdit() = _uiState.update { it.copy(editing = null, isSaving = false) }

    /**
     * PATCH solo con los campos modificados. "" borra el valor; null = sin cambios.
     * Tras el éxito se reemplaza el elemento con la respuesta del backend.
     */
    fun saveEdit(nickname: String, notes: String) {
        val favorite = _uiState.value.editing ?: return
        val newNickname = nickname.trim().takeIf { it != (favorite.nickname ?: "") }
        val newNotes = notes.trim().takeIf { it != (favorite.notes ?: "") }
        if (newNickname == null && newNotes == null) {
            cancelEdit()
            return
        }

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            when (val result = repository.update(favorite.pokemonId, newNickname, newNotes)) {
                is AppResult.Success -> {
                    val updated = result.data
                    _uiState.update { state ->
                        state.copy(
                            favorites = state.favorites.map { if (it.pokemonId == updated.pokemonId) updated else it },
                            editing = null,
                            isSaving = false,
                        )
                    }
                    _events.send(UiEvent.ShowMessage(R.string.favorite_updated))
                }
                is AppResult.Failure -> {
                    _uiState.update { it.copy(isSaving = false) }
                    _events.send(UiEvent.ShowMessage(result.error.toMessageRes()))
                }
            }
        }
    }
}
