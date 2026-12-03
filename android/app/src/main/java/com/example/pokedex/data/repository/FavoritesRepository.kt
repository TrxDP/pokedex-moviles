package com.example.pokedex.data.repository

import com.example.pokedex.core.AppResult
import com.example.pokedex.model.Favorite
import com.example.pokedex.model.FavoritesSnapshot

/**
 * CRUD de favoritos contra el backend (fuente de verdad: PostgreSQL).
 * Cada respuesta correcta se copia en la base de datos local (Room) para poder consultarla sin conexión.
 */
interface FavoritesRepository {
    /** Lista del backend; si no hay conexión, la copia local (fromCache = true). */
    suspend fun getFavorites(): AppResult<FavoritesSnapshot>

    /** `Success(null)` si el Pokémon no es favorito (404 del backend). */
    suspend fun getFavorite(pokemonId: Int): AppResult<Favorite?>

    suspend fun add(pokemonId: Int): AppResult<Favorite>

    /** null = no cambiar el campo; "" = borrarlo. */
    suspend fun update(pokemonId: Int, nickname: String?, notes: String?): AppResult<Favorite>

    /** Idempotente: si ya no existía (404) se considera éxito. */
    suspend fun remove(pokemonId: Int): AppResult<Unit>
}
