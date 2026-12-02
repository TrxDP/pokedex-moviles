package com.example.pokedex.data.repository

import com.example.pokedex.core.AppError
import com.example.pokedex.core.AppResult
import com.example.pokedex.core.map
import com.example.pokedex.core.safeApiCall
import com.example.pokedex.data.mapper.toModel
import com.example.pokedex.data.remote.PokedexApiService
import com.example.pokedex.data.remote.dto.AddFavoriteRequest
import com.example.pokedex.data.remote.dto.UpdateFavoriteRequest
import com.example.pokedex.model.Favorite
import javax.inject.Inject

class FavoritesRepositoryImpl @Inject constructor(
    private val api: PokedexApiService,
) : FavoritesRepository {

    override suspend fun getFavorites(): AppResult<List<Favorite>> =
        safeApiCall { api.getFavorites() }.map { list -> list.map { it.toModel() } }

    override suspend fun getFavorite(pokemonId: Int): AppResult<Favorite?> =
        when (val result = safeApiCall { api.getFavorite(pokemonId) }) {
            is AppResult.Success -> AppResult.Success(result.data.toModel())
            is AppResult.Failure ->
                if (result.error is AppError.NotFound) AppResult.Success(null) else result
        }

    override suspend fun add(pokemonId: Int): AppResult<Favorite> =
        safeApiCall { api.addFavorite(AddFavoriteRequest(pokemonId)) }.map { it.toModel() }

    override suspend fun update(pokemonId: Int, nickname: String?, notes: String?): AppResult<Favorite> =
        safeApiCall {
            api.updateFavorite(pokemonId, UpdateFavoriteRequest(nickname = nickname, notes = notes))
        }.map { it.toModel() }

    override suspend fun remove(pokemonId: Int): AppResult<Unit> =
        when (val result = safeApiCall { api.removeFavorite(pokemonId) }) {
            is AppResult.Success -> result
            is AppResult.Failure ->
                if (result.error is AppError.NotFound) AppResult.Success(Unit) else result
        }
}
