package com.example.pokedex.data.repository

import com.example.pokedex.core.AppError
import com.example.pokedex.core.AppResult
import com.example.pokedex.data.auth.CurrentUserProvider
import com.example.pokedex.data.local.dao.FavoriteCacheDao
import com.example.pokedex.data.local.entity.CachedFavoriteEntity
import com.example.pokedex.data.remote.PokedexApiService
import com.example.pokedex.data.remote.dto.AddFavoriteRequest
import com.example.pokedex.data.remote.dto.FavoriteDto
import com.example.pokedex.data.remote.dto.PokemonDetailDto
import com.example.pokedex.data.remote.dto.PokemonPageDto
import com.example.pokedex.data.remote.dto.PokemonSearchDto
import com.example.pokedex.data.remote.dto.PokemonTypesDto
import com.example.pokedex.data.remote.dto.UpdateFavoriteRequest
import com.example.pokedex.model.FavoritesSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/** Verifica la copia local de favoritos (Room) usando dobles de prueba en memoria. */
class FavoritesRepositoryImplTest {

    /** Backend falso: devuelve [favorites] o falla como si no hubiera red. */
    private class FakeApi(var favorites: List<FavoriteDto>, var offline: Boolean = false) : PokedexApiService {
        private fun checkNetwork() { if (offline) throw IOException("sin red") }
        override suspend fun getFavorites(): List<FavoriteDto> { checkNetwork(); return favorites }
        override suspend fun addFavorite(body: AddFavoriteRequest): FavoriteDto {
            checkNetwork()
            return FavoriteDto(body.pokemonId, "pokemon-${body.pokemonId}").also { favorites = favorites + it }
        }
        override suspend fun removeFavorite(pokemonId: Int) { checkNetwork(); favorites = favorites.filterNot { it.pokemonId == pokemonId } }
        override suspend fun getPokemonPage(limit: Int, offset: Int, type: String?, generation: Int?): PokemonPageDto = throw UnsupportedOperationException()
        override suspend fun getPokemonTypes(): PokemonTypesDto = throw UnsupportedOperationException()
        override suspend fun getPokemon(id: Int): PokemonDetailDto = throw UnsupportedOperationException()
        override suspend fun searchPokemon(name: String): PokemonSearchDto = throw UnsupportedOperationException()
        override suspend fun getFavorite(pokemonId: Int): FavoriteDto = throw UnsupportedOperationException()
        override suspend fun updateFavorite(pokemonId: Int, body: UpdateFavoriteRequest): FavoriteDto = throw UnsupportedOperationException()
    }

    /** DAO falso en memoria con la misma semántica que Room. */
    private class FakeCacheDao : FavoriteCacheDao {
        val rows = mutableMapOf<Pair<String, Int>, CachedFavoriteEntity>()
        override suspend fun getForUser(ownerUid: String) =
            rows.values.filter { it.ownerUid == ownerUid }.sortedByDescending { it.createdAt ?: 0 }
        override suspend fun upsert(favorite: CachedFavoriteEntity) { rows[favorite.ownerUid to favorite.pokemonId] = favorite }
        override suspend fun delete(ownerUid: String, pokemonId: Int) { rows.remove(ownerUid to pokemonId) }
        override suspend fun deleteAllForUser(ownerUid: String) { rows.keys.removeAll { it.first == ownerUid } }
        override suspend fun insertAll(favorites: List<CachedFavoriteEntity>) { favorites.forEach { upsert(it) } }
        override suspend fun replaceForUser(ownerUid: String, favorites: List<CachedFavoriteEntity>) {
            deleteAllForUser(ownerUid); insertAll(favorites)
        }
    }

    private class FakeUser(override val currentUid: String?) : CurrentUserProvider {
        override val uidChanges: Flow<String?> = flowOf(currentUid)
    }

    private val pikachu = FavoriteDto(25, "pikachu", nickname = "Sparky", createdAt = "2026-12-01T10:00:00Z")
    private val api = FakeApi(listOf(pikachu))
    private val cache = FakeCacheDao()
    private val repository = FavoritesRepositoryImpl(api, cache, FakeUser("uid-ash"))

    @Test
    fun `online list is returned and copied to the local cache`() = runTest {
        val result = repository.getFavorites()

        assertEquals(false, (result as AppResult.Success).data.fromCache)
        assertEquals(listOf(25), cache.getForUser("uid-ash").map { it.pokemonId })
        assertEquals("Sparky", cache.getForUser("uid-ash").single().nickname)
    }

    @Test
    fun `offline returns the cached copy`() = runTest {
        repository.getFavorites() // primera carga con red: llena la copia local
        api.offline = true

        val result = repository.getFavorites()

        val snapshot = (result as AppResult.Success<FavoritesSnapshot>).data
        assertTrue(snapshot.fromCache)
        assertEquals("pikachu", snapshot.items.single().name)
    }

    @Test
    fun `offline without cache reports the network error`() = runTest {
        api.offline = true

        assertEquals(AppResult.Failure(AppError.Network), repository.getFavorites())
    }

    @Test
    fun `add and remove keep the cache in sync`() = runTest {
        repository.add(6)
        assertEquals(setOf(6), cache.getForUser("uid-ash").map { it.pokemonId }.toSet())

        repository.remove(6)
        assertTrue(cache.getForUser("uid-ash").isEmpty())
    }

    @Test
    fun `cache is separated by user`() = runTest {
        repository.getFavorites()

        assertTrue(cache.getForUser("uid-misty").isEmpty())
    }
}
