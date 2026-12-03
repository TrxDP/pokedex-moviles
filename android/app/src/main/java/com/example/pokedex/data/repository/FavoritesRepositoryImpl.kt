package com.example.pokedex.data.repository

import com.example.pokedex.core.AppError
import com.example.pokedex.core.AppResult
import com.example.pokedex.core.map
import com.example.pokedex.core.onSuccess
import com.example.pokedex.core.safeApiCall
import com.example.pokedex.data.auth.CurrentUserProvider
import com.example.pokedex.data.local.dao.FavoriteCacheDao
import com.example.pokedex.data.mapper.toCacheEntity
import com.example.pokedex.data.mapper.toModel
import com.example.pokedex.data.remote.PokedexApiService
import com.example.pokedex.data.remote.dto.AddFavoriteRequest
import com.example.pokedex.data.remote.dto.UpdateFavoriteRequest
import com.example.pokedex.model.Favorite
import com.example.pokedex.model.FavoritesSnapshot
import javax.inject.Inject

class FavoritesRepositoryImpl @Inject constructor(
    private val api: PokedexApiService,
    private val cache: FavoriteCacheDao,
    private val currentUser: CurrentUserProvider,
) : FavoritesRepository {

    override suspend fun getFavorites(): AppResult<FavoritesSnapshot> {
        val uid = currentUser.currentUid
        return when (val result = safeApiCall { api.getFavorites() }.map { list -> list.map { it.toModel() } }) {
            is AppResult.Success -> {
                // Copia de seguridad local de lo que dijo el backend.
                if (uid != null) cache.replaceForUser(uid, result.data.map { it.toCacheEntity(uid) })
                AppResult.Success(FavoritesSnapshot(result.data, fromCache = false))
            }
            is AppResult.Failure -> {
                // Sin conexión: se usa la copia local si existe.
                val cached = if (result.error == AppError.Network && uid != null) cache.getForUser(uid) else emptyList()
                if (cached.isNotEmpty()) {
                    AppResult.Success(FavoritesSnapshot(cached.map { it.toModel() }, fromCache = true))
                } else {
                    result
                }
            }
        }
    }

    override suspend fun getFavorite(pokemonId: Int): AppResult<Favorite?> =
        when (val result = safeApiCall { api.getFavorite(pokemonId) }) {
            is AppResult.Success -> AppResult.Success(result.data.toModel())
            is AppResult.Failure ->
                if (result.error is AppError.NotFound) AppResult.Success(null) else result
        }

    override suspend fun add(pokemonId: Int): AppResult<Favorite> =
        safeApiCall { api.addFavorite(AddFavoriteRequest(pokemonId)) }
            .map { it.toModel() }
            .onSuccess { saveInCache(it) }

    override suspend fun update(pokemonId: Int, nickname: String?, notes: String?): AppResult<Favorite> =
        safeApiCall { api.updateFavorite(pokemonId, UpdateFavoriteRequest(nickname = nickname, notes = notes)) }
            .map { it.toModel() }
            .onSuccess { saveInCache(it) }

    override suspend fun remove(pokemonId: Int): AppResult<Unit> {
        val result = when (val apiResult = safeApiCall { api.removeFavorite(pokemonId) }) {
            is AppResult.Success -> apiResult
            is AppResult.Failure ->
                if (apiResult.error is AppError.NotFound) AppResult.Success(Unit) else apiResult
        }
        if (result is AppResult.Success) currentUser.currentUid?.let { cache.delete(it, pokemonId) }
        return result
    }

    private suspend fun saveInCache(favorite: Favorite) {
        currentUser.currentUid?.let { cache.upsert(favorite.toCacheEntity(it)) }
    }
}
