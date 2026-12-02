package com.example.pokedex.data.repository

import com.example.pokedex.core.AppResult
import com.example.pokedex.model.Favorite

/** CRUD de favoritos contra el backend (fuente de verdad: PostgreSQL). Sin almacenamiento local. */
interface FavoritesRepository {
    suspend fun getFavorites(): AppResult<List<Favorite>>

    /** `Success(null)` si el Pokémon no es favorito (404 del backend). */
    suspend fun getFavorite(pokemonId: Int): AppResult<Favorite?>

    suspend fun add(pokemonId: Int): AppResult<Favorite>

    /** null = no cambiar el campo; "" = borrarlo. */
    suspend fun update(pokemonId: Int, nickname: String?, notes: String?): AppResult<Favorite>

    /** Idempotente: si ya no existía (404) se considera éxito. */
    suspend fun remove(pokemonId: Int): AppResult<Unit>
}
